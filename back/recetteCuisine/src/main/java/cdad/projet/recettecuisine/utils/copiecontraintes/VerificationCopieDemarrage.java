package cdad.projet.recettecuisine.utils.copiecontraintes;

import java.util.Arrays;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Component;

/**
 * Contrôle au démarrage de Spring : refuse de lancer l'application si un DTO annoté {@link CopieContraintes}
 * n'a pas reçu ses contraintes (compilation IDE sans {@code mvn process-classes}) ou si une source a changé
 * depuis la copie. Sans ce contrôle, la validation serait silencieusement incomplète.
 *
 * <p>Relit {@link TamponCopieDto} et recalcule l'empreinte avec {@link MoteurCopieContraintes#empreinte}.
 * Les DTO abstraits ne sont pas scannés.
 */
@Component
public class VerificationCopieDemarrage implements SmartInitializingSingleton {
    @Override
    public void afterSingletonsInstantiated() {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(CopieContraintes.class));
        ClassLoader loader = getClass().getClassLoader();
        for (var candidate : scanner.findCandidateComponents("cdad.projet.recettecuisine")) {
            try { verifier(Class.forName(candidate.getBeanClassName(), false, loader)); }
            catch (ClassNotFoundException error) { throw new IllegalStateException("DTO inaccessible", error); }
        }
    }

    /**
     * Vérifie un DTO : tampon présent et à la bonne version, empreinte identique, annotations attendues présentes.
     *
     * @throws IllegalStateException copie absente, périmée ou incomplète
     */
    public static void verifier(Class<?> dto) {
        var configuration = dto.getDeclaredAnnotation(CopieContraintes.class);
        if (configuration == null) return;
        var applied = dto.getDeclaredAnnotation(TamponCopieDto.class);
        if (applied == null || applied.version() != MoteurCopieContraintes.VERSION) {
            throw new IllegalStateException("Annotations non copiées : " + dto.getName() + ". Exécuter mvn process-classes avant le lancement.");
        }
        var copier = new MoteurCopieContraintes(name -> {
            try (var stream = dto.getClassLoader().getResourceAsStream(name + ".class")) {
                if (stream == null) throw new IllegalStateException("Classe source absente : " + name);
                return stream.readAllBytes();
            } catch (java.io.IOException error) { throw new java.io.UncheckedIOException(error); }
        });
        if (!applied.empreinte().equals(copier.empreinte(dto, configuration.value()))) {
            throw new IllegalStateException("Source modifiée depuis la copie : " + dto.getName() + ". Relancer mvn process-classes.");
        }
        // Les annotations CLASS ne sont pas accessibles en réflexion : vérifier aussi le bytecode, lu une seule fois.
        var node = MoteurCopieContraintes.read(lireDto(dto));
        for (String item : applied.annotations()) {
            int separator = item.indexOf('|');
            if (separator <= 0) throw new IllegalStateException("Métadonnées de copie invalides : " + dto.getName());
            try {
                String name = item.substring(0, separator);
                String descriptor = item.substring(separator + 1);
                java.lang.reflect.AnnotatedElement member;
                java.util.List<org.objectweb.asm.tree.AnnotationNode> visible, invisible;
                var types = new java.util.ArrayList<org.objectweb.asm.tree.TypeAnnotationNode>();
                if (name.endsWith("()")) {
                    String getter = name.substring(0, name.length() - 2);
                    member = dto.getDeclaredMethod(getter);
                    var compiled = node.methods.stream().filter(m -> m.name.equals(getter) && m.desc.startsWith("()")).findFirst().orElseThrow();
                    visible = compiled.visibleAnnotations;
                    invisible = compiled.invisibleAnnotations;
                    if (compiled.visibleTypeAnnotations != null) types.addAll(compiled.visibleTypeAnnotations);
                    if (compiled.invisibleTypeAnnotations != null) types.addAll(compiled.invisibleTypeAnnotations);
                } else {
                    member = dto.getDeclaredField(name);
                    var compiled = node.fields.stream().filter(f -> f.name.equals(name)).findFirst().orElseThrow();
                    visible = compiled.visibleAnnotations;
                    invisible = compiled.invisibleAnnotations;
                    if (compiled.visibleTypeAnnotations != null) types.addAll(compiled.visibleTypeAnnotations);
                    if (compiled.invisibleTypeAnnotations != null) types.addAll(compiled.invisibleTypeAnnotations);
                }
                // Élément d'une liste, « membre|chemin|descripteur » : présence vérifiée dans le bytecode chargé.
                int element = descriptor.indexOf('|');
                if (element >= 0) {
                    String chemin = descriptor.substring(0, element);
                    String type = descriptor.substring(element + 1);
                    if (types.stream().noneMatch(a -> a.typePath != null && a.typePath.toString().equals(chemin) && a.desc.equals(type))) {
                        throw new IllegalStateException("Annotation d'élément attendue absente : " + dto.getName() + "." + name);
                    }
                    continue;
                }
                boolean present = MoteurCopieContraintes.find(visible, descriptor) != null
                        || MoteurCopieContraintes.find(invisible, descriptor) != null;
                if (!present) throw new IllegalStateException("Annotation attendue absente : " + dto.getName() + "." + name);
                if (MoteurCopieContraintes.find(visible, descriptor) != null
                        && Arrays.stream(member.getDeclaredAnnotations()).noneMatch(a -> a.annotationType().descriptorString().equals(descriptor))) {
                    throw new IllegalStateException("Annotation runtime absente : " + dto.getName() + "." + name);
                }
            } catch (ReflectiveOperationException error) { throw new IllegalStateException("Attribut ou getter attendu absent : " + item, error); }
        }
    }

    /** Bytecode du DTO tel que chargé : les annotations CLASS n'existent que là. */
    private static byte[] lireDto(Class<?> dto) {
        try (var stream = dto.getResourceAsStream("/" + dto.getName().replace('.', '/') + ".class")) {
            if (stream == null) throw new IllegalStateException("Bytecode du DTO introuvable : " + dto.getName());
            return stream.readAllBytes();
        } catch (java.io.IOException error) { throw new java.io.UncheckedIOException(error); }
    }
}
