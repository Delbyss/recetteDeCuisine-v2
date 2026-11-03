package cdad.projet.recettecuisine.utils.copiecontraintes;

import cdad.projet.recettecuisine.utils.copiecontraintes.ProprieteBean.Membre;
import java.lang.reflect.Array;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.objectweb.asm.*;
import org.objectweb.asm.signature.*;
import org.objectweb.asm.tree.*;

/**
 * Moteur de la copie : transforme le bytecode d'un DTO annoté {@link CopieContraintes}.
 * Appelé par {@link LanceurCopieContraintes} au build, et par {@link VerificationCopieDemarrage}
 * (seulement {@link #empreinte}) au démarrage.
 *
 * <p>Travaille sur le bytecode avec ASM : aucune entité n'est chargée ni instanciée. Raisonne en
 * {@link ProprieteBean propriétés} comme Bean Validation : une propriété est déclarée par un attribut et/ou des
 * getters ({@link GetterBeanValidation}). Pour chaque propriété du DTO, {@link #copier} :
 * <ol>
 *   <li>retire les contraintes copiées au passage précédent (repérées par {@link MarqueurMembreCopie}) ;</li>
 *   <li>trouve la propriété source ({@link #selection}, {@link #source}) ;</li>
 *   <li>réunit ses contraintes (attribut + getters de toute la hiérarchie), filtrées et non redéfinies
 *       localement ({@link #contraintesACopier}) ;</li>
 *   <li>les clone sur l'attribut du DTO, ou à défaut sur son getter, puis pose {@link MarqueurMembreCopie}.</li>
 * </ol>
 * Pose enfin {@link TamponCopieDto} sur la classe. Toute incohérence lève {@link IllegalArgumentException}.
 *
 * <p>Vocabulaire : <b>descripteur</b> = nom ASM d'un type ({@code Ljakarta/validation/constraints/Size;}) ;
 * <b>famille</b> = contrainte logique ({@code Size.List} appartient à la famille {@code Size}) ;
 * <b>signature</b> = type générique complet ({@code Ljava/util/List<Ljava/lang/String;>;}).
 */
public final class MoteurCopieContraintes {
    /** À incrémenter quand le format de la copie change : les anciens DTO copiés sont alors refusés au démarrage. */
    static final int VERSION = 6;
    static final String CONFIGURATION = Type.getDescriptor(CopieContraintes.class);
    static final String EXCLUDE = Type.getDescriptor(CopieContraintes.Exclude.class);
    static final String INCLUDE = Type.getDescriptor(CopieContraintes.Include.class);
    static final String TAMPON_DTO = Type.getDescriptor(TamponCopieDto.class);
    static final String MARQUEUR_MEMBRE = Type.getDescriptor(MarqueurMembreCopie.class);
    static final String CONSTRAINT = "Ljakarta/validation/Constraint;";
    private static final String REPEATABLE = "Ljava/lang/annotation/Repeatable;";
    /** Seules contraintes transférables entre types différents (ex. relation {@code Recette} vers {@code Long}). */
    private static final Set<String> UNIVERSAL_CONSTRAINTS = Set.of(
            "Ljakarta/validation/constraints/NotNull;", "Ljakarta/validation/constraints/Null;");
    private final Function<String, byte[]> reader;
    /** Classes déjà lues pendant une copie, par nom interne ; vidé à chaque {@link #copier}. */
    private final Map<String, ClassNode> cache = new HashMap<>();

    /** @param reader donne le bytecode d'une classe à partir de son nom interne ({@code cdad/.../Recette}) */
    public MoteurCopieContraintes(Function<String, byte[]> reader) { this.reader = Objects.requireNonNull(reader); }

    /**
     * Résultat d'une copie.
     *
     * @param bytecode        bytecode final du DTO
     * @param nonPrisEnCompte propriétés source sans correspondance dans le DTO (« type nom »), pour le rapport
     * @param nouveaux        propriétés DTO sans correspondance source, pour le rapport
     * @param surGetter       cas particulier : contraintes posées sur un getter du DTO (« getId() : @Positive (Recette.id) »)
     * @param sources         noms qualifiés des classes sources
     */
    public record Resultat(byte[] bytecode, List<String> nonPrisEnCompte, List<String> nouveaux,
                           List<String> surGetter, List<String> sources) {}

    /**
     * Copie les contraintes dans un DTO. Idempotent : un second passage sur le même bytecode donne le même résultat.
     *
     * @param original bytecode du DTO ; renvoyé tel quel s'il n'est pas annoté {@link CopieContraintes}
     * @throws IllegalArgumentException configuration invalide (source introuvable, types incompatibles…)
     */
    public Resultat copier(byte[] original) {
        cache.clear();
        ClassNode dto = read(original);
        AnnotationNode configuration = find(dto.visibleAnnotations, CONFIGURATION);
        if (configuration == null) return new Resultat(original, List.of(), List.of(), List.of(), List.of());
        if ((dto.access & Opcodes.ACC_RECORD) != 0) throw erreur("Le DTO doit être une classe mutable : " + dto.name);
        List<Type> sourceTypes = types(configuration, "value", List.of());
        if (sourceTypes.isEmpty()) throw erreur("Aucune source pour " + dto.name);
        boolean explicitOnly = Boolean.TRUE.equals(value(configuration, "onlyExplicitlyIncluded"));

        Map<String, byte[]> empreinte = new TreeMap<>();
        Map<String, ProprieteBean> sources = proprietesSources(sourceTypes, empreinte);
        // Les propriétés héritées appartiennent déjà au contrat du DTO. Leur parent partagé
        // conserve ses propres annotations : ne jamais le modifier selon l'entité d'un enfant.
        Map<String, ProprieteBean> heritees = new LinkedHashMap<>();
        collect(dto.superName, parentVariables(dto, Map.of()), heritees, empreinte);
        Map<String, ProprieteBean> propres = proprietesPropres(dto);
        propres.values().forEach(p -> p.membres().forEach(MoteurCopieContraintes::clearCopied));

        Set<String> declared = new HashSet<>();
        List<String> added = new ArrayList<>();
        List<String> surGetter = new ArrayList<>();
        List<String> expected = new ArrayList<>();
        for (ProprieteBean heritee : heritees.values()) {
            if (propres.containsKey(heritee.nom)) continue; // getter redéfini dans le DTO : traité avec les propriétés propres
            Selection selection = selection(heritee, explicitOnly);
            ProprieteBean source = source(sources, selection, dto.name, heritee.nom);
            if (source != null) declared.add(selection.sourceField());
            else if (heritee.attribut != null) added.add(display(heritee.signature) + " " + heritee.nom);
            if (source != null && selection.enabled()) verifierHerite(dto, heritee, source, selection);
        }
        for (ProprieteBean propre : propres.values()) {
            if (propre.attribut != null && heritees.containsKey(propre.nom)) {
                throw erreur("Attribut DTO masquant un attribut hérité : " + dto.name + "." + propre.nom);
            }
            Selection selection = selection(propre, explicitOnly);
            ProprieteBean source = source(sources, selection, dto.name, propre.nom);
            if (source == null) {
                // Un getter seul (propriété calculée) sans correspondance n'est pas un attribut : rien à signaler.
                if (propre.attribut != null || heritees.containsKey(propre.nom)) added.add(display(propre.signature) + " " + propre.nom);
                continue;
            }
            declared.add(selection.sourceField());
            if (!selection.enabled()) continue;
            List<AnnotationSource> selected = contraintesACopier(propre, source, selection);
            verifierType(dto.name, propre.nom, propre.signature, source, selection, selected);
            Membre cible = propre.attribut != null ? propre.attribut : propre.getters.getLast();
            poser(cible, selected, expected);
            if (cible.estGetter() && !selected.isEmpty()) {
                surGetter.add(cible.libelle() + " : " + noms(selected) + " (" + simple(source.proprietaire()) + "." + source.nom + ")");
            }
        }
        List<String> omitted = sources.values().stream().filter(p -> !declared.contains(p.nom))
                .map(p -> display(p.signature) + " " + p.nom).toList();
        if (dto.visibleAnnotations == null) dto.visibleAnnotations = new ArrayList<>();
        dto.visibleAnnotations.removeIf(a -> a.desc.equals(TAMPON_DTO));
        AnnotationNode applied = new AnnotationNode(TAMPON_DTO);
        applied.values = new ArrayList<>(List.of("version", VERSION, "empreinte", digest(empreinte), "annotations", expected));
        dto.visibleAnnotations.add(applied);
        ClassWriter writer = new ClassWriter(0);
        dto.accept(writer);
        return new Resultat(writer.toByteArray(), omitted, added.stream().distinct().toList(), surGetter,
                sourceTypes.stream().map(Type::getClassName).toList());
    }

    /**
     * Recalcule au démarrage l'empreinte enregistrée dans {@link TamponCopieDto#empreinte()} :
     * bytecode des sources et des parents du DTO. Une différence signale une source recompilée sans copie.
     */
    String empreinte(Class<?> dto, Class<?>[] sources) {
        Map<String, byte[]> bytes = new TreeMap<>();
        for (Class<?> source : sources) collect(Type.getInternalName(source), Map.of(), new LinkedHashMap<>(), bytes);
        ClassNode target = node(Type.getInternalName(dto));
        collect(target.superName, parentVariables(target, Map.of()), new LinkedHashMap<>(), bytes);
        return digest(bytes);
    }

    /**
     * Propriétés de toutes les sources. Un même nom dans deux sources est refusé. Un getter seul sans contrainte
     * (méthode calculée de l'entité) est ignoré : il n'y a rien à copier et ce n'est pas un attribut à signaler.
     */
    private Map<String, ProprieteBean> proprietesSources(List<Type> sourceTypes, Map<String, byte[]> empreinte) {
        Map<String, ProprieteBean> result = new LinkedHashMap<>();
        for (Type type : sourceTypes) {
            Map<String, ProprieteBean> proprietes = new LinkedHashMap<>();
            collect(type.getInternalName(), Map.of(), proprietes, empreinte);
            for (ProprieteBean propriete : proprietes.values()) {
                if (propriete.attribut == null && propriete.getters.stream().noneMatch(this::porteContrainte)) continue;
                if (result.putIfAbsent(propriete.nom, propriete) != null) throw erreur("Attribut source en doublon : " + propriete.nom);
            }
        }
        return result;
    }

    /** Propriétés déclarées par le DTO lui-même : ses attributs d'instance et ses getters. */
    private Map<String, ProprieteBean> proprietesPropres(ClassNode dto) {
        Map<String, ProprieteBean> result = new LinkedHashMap<>();
        for (FieldNode field : dto.fields) {
            if (!instance(field)) {
                if (configure(field.visibleAnnotations)) throw erreur("Include/Exclude interdit sur un champ statique ou synthétique : " + dto.name + "." + field.name);
                continue;
            }
            ProprieteBean propriete = result.computeIfAbsent(field.name, ProprieteBean::new);
            propriete.attribut = Membre.de(field, dto.name);
            propriete.signature = signature(field);
        }
        for (MethodNode method : dto.methods) {
            String nom = GetterBeanValidation.nomPropriete(method);
            if (nom == null) {
                if (configure(method.visibleAnnotations)) throw erreur("Include/Exclude exige un attribut d'instance ou un getter (get/is/has) : " + dto.name + "." + method.name);
                continue;
            }
            ProprieteBean propriete = result.computeIfAbsent(nom, ProprieteBean::new);
            propriete.getters.add(Membre.de(method, dto.name));
            if (propriete.signature == null) propriete.signature = GetterBeanValidation.signatureRetour(method);
        }
        return result;
    }

    /**
     * Ajoute à {@code proprietes} les propriétés de {@code name} et de ses parents (attributs d'instance et getters),
     * types génériques résolus (ex. {@code Base<Long>.id} devient {@code Long}), et à {@code bytes} leur bytecode
     * pour l'empreinte. Les parents sont lus d'abord : les getters sont rangés du plus haut au plus bas.
     *
     * @param variables valeurs des paramètres génériques de {@code name} (ex. {@code T -> Ljava/lang/Long;})
     */
    private void collect(String name, Map<String, String> variables, Map<String, ProprieteBean> proprietes, Map<String, byte[]> bytes) {
        if (name == null || name.equals("java/lang/Object") || name.equals("java/lang/Record")) return;
        bytes.put(name, reader.apply(name));
        ClassNode type = node(name);
        if (type.superName != null) collect(type.superName, parentVariables(type, variables), proprietes, bytes);
        for (FieldNode field : type.fields) {
            if (!instance(field)) continue;
            ProprieteBean propriete = proprietes.computeIfAbsent(field.name, ProprieteBean::new);
            if (propriete.attribut != null) throw erreur("Attribut source en doublon : " + field.name);
            propriete.attribut = Membre.de(field, name);
            propriete.signature = resolve(signature(field), variables); // l'attribut prime sur le type d'un getter
        }
        for (MethodNode method : type.methods) {
            String nom = GetterBeanValidation.nomPropriete(method);
            if (nom == null) continue;
            ProprieteBean propriete = proprietes.computeIfAbsent(nom, ProprieteBean::new);
            propriete.getters.add(Membre.de(method, name));
            if (propriete.signature == null) propriete.signature = resolve(GetterBeanValidation.signatureRetour(method), variables);
        }
    }

    /** Valeurs des paramètres génériques du parent de {@code type}, vues depuis {@code type}. */
    private Map<String, String> parentVariables(ClassNode type, Map<String, String> variables) {
        var result = new LinkedHashMap<String, String>();
        Shape shape = shape(type);
        if (shape.parent() != null && type.superName != null) {
            List<String> args = arguments(resolve(shape.parent(), variables));
            List<String> names = shape(node(type.superName)).parameters();
            for (int i = 0; i < Math.min(names.size(), args.size()); i++) result.put(names.get(i), args.get(i));
        }
        return result;
    }

    /** {@code true} si l'annotation (ou sa famille) est une contrainte Jakarta, c.-à-d. porte {@code @Constraint}. */
    private boolean contrainte(AnnotationNode annotation) {
        String family = family(annotation);
        return all(node(Type.getType(family).getInternalName())).stream().anyMatch(a -> CONSTRAINT.equals(a.node().desc));
    }

    private boolean porteContrainte(Membre membre) {
        return all(membre).stream().anyMatch(a -> contrainte(a.node()));
    }

    /**
     * Configuration de copie d'une propriété DTO, lue depuis {@link CopieContraintes.Include}/{@link CopieContraintes.Exclude}.
     *
     * @param sourceField nom de la propriété source
     * @param explicit    {@code Include} présent : une source introuvable devient une erreur
     * @param enabled     la copie a lieu (ni {@code Exclude}, ni mode explicite sans {@code Include})
     * @param only        familles autorisées (descripteurs) ; vide = toutes
     * @param except      familles refusées (descripteurs)
     */
    private record Selection(String sourceField, boolean explicit, boolean enabled,
                             Set<String> only, Set<String> except) {
        boolean accepts(String descriptor, String family) {
            return (only.isEmpty() || only.contains(descriptor) || only.contains(family))
                    && !except.contains(descriptor) && !except.contains(family);
        }
    }

    /**
     * Lit et valide la configuration d'une propriété, posée sur son attribut ou sur son getter (pas de contradiction
     * entre les deux) ; {@code explicitOnly} vient de {@link CopieContraintes#onlyExplicitlyIncluded()}.
     */
    private Selection selection(ProprieteBean propriete, boolean explicitOnly) {
        List<AnnotationNode> includes = new ArrayList<>();
        boolean excluded = false;
        for (Membre membre : propriete.membres()) {
            AnnotationNode include = find(membre.visibles(), INCLUDE);
            if (include != null) includes.add(include);
            excluded |= find(membre.visibles(), EXCLUDE) != null;
        }
        if (!includes.isEmpty() && excluded) {
            throw erreur("Include et Exclude contradictoires pour " + propriete.nom + " (attribut ou getter) : n'en garder qu'un.");
        }
        if (includes.stream().map(MoteurCopieContraintes::cle).distinct().count() > 1) {
            throw erreur("Include différents sur l'attribut et le getter de " + propriete.nom + " : n'en garder qu'un.");
        }
        AnnotationNode include = includes.isEmpty() ? null : includes.getFirst();
        Set<String> only = descriptors(include, "only", propriete.nom);
        Set<String> except = descriptors(include, "except", propriete.nom);
        if (!only.isEmpty() && !except.isEmpty()) throw erreur("only et except incompatibles pour " + propriete.nom);
        String source = include == null ? "" : (String) value(include, "sourceField");
        if (source == null) source = "";
        if (!source.isEmpty() && (source.isBlank() || !source.equals(source.strip()))) {
            throw erreur("sourceField invalide pour " + propriete.nom + " : '" + source + "'");
        }
        return new Selection(source.isEmpty() ? propriete.nom : source, include != null,
                !excluded && (!explicitOnly || include != null), only, except);
    }

    /** Descripteurs des familles listées dans {@code only} ou {@code except} ; refuse ce qui n'est pas une contrainte. */
    private Set<String> descriptors(AnnotationNode annotation, String key, String target) {
        if (annotation == null) return Set.of();
        Set<String> result = new HashSet<>();
        for (Type type : types(annotation, key, List.of())) {
            ClassNode candidate = node(type.getInternalName());
            String descriptor = type.getDescriptor();
            if (contrainte(new AnnotationNode(descriptor))) {
                result.add(descriptor);
                continue;
            }
            // Accepte aussi Size.List.class, normalisé vers la famille Size.class.
            MethodNode value = candidate.methods.stream().filter(m -> m.name.equals("value") && m.desc.startsWith("()[L"))
                    .findFirst().orElse(null);
            if (value != null) {
                Type element = Type.getReturnType(value.desc).getElementType();
                AnnotationNode repeatable = find(node(element.getInternalName()).visibleAnnotations, REPEATABLE);
                if (repeatable != null && type.equals(value(repeatable, "value"))
                        && contrainte(new AnnotationNode(element.getDescriptor()))) {
                    result.add(element.getDescriptor());
                    continue;
                }
            }
            throw erreur("Le filtre " + key + " de " + target + " doit désigner une contrainte Jakarta Validation : " + type.getClassName());
        }
        return Set.copyOf(result);
    }

    /** Propriété source de la propriété DTO, ou {@code null} ; erreur si l'{@code Include} explicite ne trouve rien. */
    private ProprieteBean source(Map<String, ProprieteBean> sources, Selection selection, String dto, String target) {
        ProprieteBean source = sources.get(selection.sourceField());
        if (source == null && selection.explicit()) {
            throw erreur("Champ source introuvable : " + selection.sourceField() + " pour " + dto + "." + target);
        }
        return source;
    }

    /**
     * Contraintes de la source à copier : celles de tous ses membres (attribut + getters, cumulés comme en
     * Bean Validation), filtrées par la sélection. Une famille déjà écrite dans le DTO, sur l'attribut ou sur le
     * getter, n'est pas copiée : la règle locale remplace celle de la source.
     */
    private List<AnnotationSource> contraintesACopier(ProprieteBean cible, ProprieteBean source, Selection selection) {
        Set<String> local = new HashSet<>();
        cible.membres().forEach(m -> all(m).forEach(a -> local.add(family(a.node()))));
        List<AnnotationSource> candidates = source.membres().stream().flatMap(m -> all(m).stream()).filter(a -> {
            String family = family(a.node());
            return selection.accepts(a.node().desc, family) && !local.contains(family) && contrainte(a.node());
        }).toList();
        return fusionner(candidates, source);
    }

    /**
     * Regroupe les contraintes cumulées par famille, avec le même effet qu'en Bean Validation, qui les applique toutes :
     * une contrainte identique déclarée deux fois (attribut et getter) n'est copiée qu'une fois ; des valeurs différentes
     * ({@code @Size(max = 50)} et {@code @Size(max = 100)}) sont réunies dans le conteneur répétable ({@code @Size.List}).
     * Une contrainte non répétable déclarée avec des valeurs différentes ne peut pas être reproduite : erreur.
     */
    private List<AnnotationSource> fusionner(List<AnnotationSource> candidates, ProprieteBean source) {
        Map<String, Map<String, AnnotationSource>> parFamille = new LinkedHashMap<>();
        for (AnnotationSource candidate : candidates) {
            String family = family(candidate.node());
            List<?> elements = family.equals(candidate.node().desc) ? List.of(candidate.node()) : (List<?>) value(candidate.node(), "value");
            for (Object element : elements) {
                AnnotationNode node = (AnnotationNode) element;
                parFamille.computeIfAbsent(family, f -> new LinkedHashMap<>()).putIfAbsent(cle(node), new AnnotationSource(node, candidate.visible()));
            }
        }
        List<AnnotationSource> result = new ArrayList<>();
        parFamille.forEach((family, distinctes) -> {
            if (distinctes.size() == 1) { result.add(distinctes.values().iterator().next()); return; }
            AnnotationNode repeatable = find(node(Type.getType(family).getInternalName()).visibleAnnotations, REPEATABLE);
            if (repeatable == null) {
                throw erreur("Contrainte @" + simple(Type.getType(family).getInternalName()) + " déclarée avec des valeurs différentes"
                        + " sur " + simple(source.proprietaire()) + "." + source.nom + " (attribut et/ou getters) et non répétable :"
                        + " impossible de la copier telle que Bean Validation l'applique. Unifier ces déclarations.");
            }
            AnnotationNode conteneur = new AnnotationNode(((Type) value(repeatable, "value")).getDescriptor());
            conteneur.values = new ArrayList<>(List.of("value", distinctes.values().stream().map(AnnotationSource::node).toList()));
            result.add(new AnnotationSource(conteneur, distinctes.values().stream().anyMatch(AnnotationSource::visible)));
        });
        return result;
    }

    /** Un changement explicite de type ne transfère que les contraintes universelles de nullabilité.
     * Les autres contraintes restent locales : aucune compatibilité de validateur personnalisé n'est devinée.
     */
    private void verifierType(String dto, String target, String signature, ProprieteBean source,
            Selection selection, List<AnnotationSource> selected) {
        if (source.signature.equals(signature)) return;
        if (!selection.explicit() || selected.stream().anyMatch(a -> !UNIVERSAL_CONSTRAINTS.contains(family(a.node())))) {
            throw erreur("Type différent pour " + dto + "." + target + " : " + display(source.signature)
                    + " -> " + display(signature) + ". Utiliser Exclude, ou Include avec une sélection de contraintes"
                    + " universelles (NotNull/Null) ; les autres contraintes doivent rester locales.");
        }
    }

    /**
     * Cas particulier : la propriété est héritée d'un parent DTO partagé et la source lui donne des règles.
     * Le parent n'est jamais modifié et la règle n'est jamais ignorée : le build échoue avec les solutions.
     */
    private void verifierHerite(ClassNode dto, ProprieteBean heritee, ProprieteBean source, Selection selection) {
        List<AnnotationSource> selected = contraintesACopier(heritee, source, selection);
        verifierType(dto.name, heritee.nom, heritee.signature, source, selection, selected);
        if (selected.isEmpty()) return;
        String parent = simple(heritee.proprietaire());
        String type = display(heritee.signature);
        String getter = GetterBeanValidation.nomGetterConseille(heritee.nom, heritee.signature);
        throw erreur("""
                /!\\ Cas particulier, attribut hérité : %1$s.%2$s porte %3$s, mais %2$s est déclaré dans %4$s, parent partagé par d'autres DTO.
                Pourquoi : le copieur ne modifie jamais un parent partagé (tous ses enfants recevraient les règles de %1$s),
                et ignorer la règle la ferait disparaître sans prévenir.
                Solutions :
                  1. Redéfinir le getter dans %5$s pour y recevoir la règle (ou y ajouter @CopieContraintes.Exclude pour ne rien copier) :
                         @Override public %6$s %7$s() { return super.%7$s(); }
                  2. Déclarer la même contrainte dans %4$s.%2$s : une règle locale prime sur la règle copiée.
                """.formatted(simple(source.proprietaire()), heritee.nom, noms(selected), parent, simple(dto.name), type, getter));
    }

    /** Paramètres génériques d'une classe ({@code T}…) et signature de son parent ({@code Base<TT;>}). */
    private record Shape(List<String> parameters, String parent) {}
    private static Shape shape(ClassNode type) {
        if (type.signature == null) return new Shape(List.of(), null);
        var names = new ArrayList<String>();
        var parent = new SignatureWriter();
        new SignatureReader(type.signature).accept(new SignatureVisitor(Opcodes.ASM9) {
            @Override public void visitFormalTypeParameter(String name) { names.add(name); }
            @Override public SignatureVisitor visitSuperclass() { return parent; }
        });
        return new Shape(names, parent.toString());
    }

    /** Remplace dans {@code signature} les variables de type par leur valeur ({@code TT;} devient {@code Ljava/lang/Long;}). */
    private static String resolve(String signature, Map<String, String> variables) {
        var writer = new SignatureWriter() {
            @Override public void visitTypeVariable(String name) {
                String replacement = variables.get(name);
                if (replacement == null || replacement.equals("T" + name + ";")) super.visitTypeVariable(name);
                else new SignatureReader(replacement).acceptType(this);
            }
        };
        new SignatureReader(signature).acceptType(writer);
        return writer.toString();
    }

    /** Arguments génériques de premier niveau : {@code Map<K, List<V>>} donne {@code [K, List<V>]}. */
    private static List<String> arguments(String signature) {
        int start = signature.indexOf('<');
        if (start < 0) return List.of();
        var result = new ArrayList<String>();
        int pos = start + 1;
        while (signature.charAt(pos) != '>') {
            int end = typeEnd(signature, pos);
            result.add(signature.substring(pos, end));
            pos = end;
        }
        return result;
    }

    /** Position juste après le type qui commence à {@code pos} dans une signature. */
    private static int typeEnd(String text, int pos) {
        char c = text.charAt(pos);
        if (c == '[' || c == '+' || c == '-') return typeEnd(text, pos + 1);
        if (c != 'L' && c != 'T') return pos + 1;
        int depth = 0;
        while (pos < text.length()) {
            c = text.charAt(pos++);
            if (c == '<') depth++;
            if (c == '>') depth--;
            if (c == ';' && depth == 0) return pos;
        }
        throw new IllegalArgumentException("Signature Java invalide : " + text);
    }

    /** Type lisible dans le rapport, sans noms de package ni annotations. */
    static String display(String signature) {
        char c = signature.charAt(0);
        if (c == '[') return display(signature.substring(1)) + "[]";
        if (c == 'T') return signature.substring(1, signature.length() - 1);
        if (c == '*') return "?";
        if (c == '+' || c == '-') return "? " + (c == '+' ? "extends " : "super ") + display(signature.substring(1));
        if (c != 'L') return Type.getType(signature).getClassName();
        int generic = signature.indexOf('<');
        String raw = signature.substring(1, generic < 0 ? signature.length() - 1 : generic);
        String simple = raw.substring(raw.lastIndexOf('/') + 1).replace('$', '.');
        return generic < 0 ? simple : simple + arguments(signature).stream().map(MoteurCopieContraintes::display)
                .collect(java.util.stream.Collectors.joining(", ", "<", ">"));
    }

    /** Regroupe les contraintes répétables sous leur type logique, pour permettre leur remplacement local. */
    private String family(AnnotationNode annotation) {
        Object value = value(annotation, "value");
        if (!(value instanceof List<?> list) || list.isEmpty() || !(list.getFirst() instanceof AnnotationNode nested)) return annotation.desc;
        if (list.stream().anyMatch(a -> !(a instanceof AnnotationNode n) || !n.desc.equals(nested.desc))) return annotation.desc;
        AnnotationNode repeatable = find(node(Type.getType(nested.desc).getInternalName()).visibleAnnotations, REPEATABLE);
        return repeatable != null && Type.getType(annotation.desc).equals(value(repeatable, "value")) ? nested.desc : annotation.desc;
    }

    /** Retire les contraintes copiées au passage précédent et leur {@link MarqueurMembreCopie}. */
    private static void clearCopied(Membre membre) {
        AnnotationNode marker = find(membre.invisibles(), MARQUEUR_MEMBRE);
        if (marker == null) return;
        Object value = value(marker, "value");
        if (!(value instanceof List<?> descriptors)) throw erreur("Marqueur de copie invalide : " + membre.libelle());
        if (membre.visibles() != null) membre.visibles().removeIf(a -> descriptors.contains(a.desc));
        membre.invisibles().removeIf(a -> a.desc.equals(MARQUEUR_MEMBRE) || descriptors.contains(a.desc));
    }

    /**
     * Clone les contraintes sur le membre cible (liste RUNTIME ou CLASS selon la source), pose
     * {@link MarqueurMembreCopie} et ajoute « membre|descripteur » à {@code expected} pour {@link TamponCopieDto}.
     */
    private static void poser(Membre cible, List<AnnotationSource> selected, List<String> expected) {
        var injected = new ArrayList<String>();
        for (AnnotationSource annotation : selected) {
            AnnotationNode copy = cloneAnnotation(annotation.node());
            cible.liste(annotation.visible()).add(copy);
            injected.add(copy.desc);
            expected.add(cible.libelle() + "|" + copy.desc);
        }
        if (injected.isEmpty()) return;
        AnnotationNode marker = new AnnotationNode(MARQUEUR_MEMBRE);
        marker.values = new ArrayList<>(List.of("value", injected));
        cible.liste(false).add(marker);
    }

    /**
     * Forme canonique d'une valeur d'annotation, attributs triés par nom : deux contraintes de même clé sont
     * identiques ({@code @Size(min = 1, max = 5)} et {@code @Size(max = 5, min = 1)} comprises).
     */
    private static String cle(Object valeur) {
        if (valeur instanceof AnnotationNode annotation) {
            var paires = new TreeMap<String, String>();
            for (int i = 0; annotation.values != null && i < annotation.values.size(); i += 2) {
                paires.put((String) annotation.values.get(i), cle(annotation.values.get(i + 1)));
            }
            return "@" + annotation.desc + paires;
        }
        if (valeur instanceof List<?> liste) return liste.stream().map(MoteurCopieContraintes::cle).collect(Collectors.joining(",", "[", "]"));
        if (valeur instanceof String[] enumeration) return "enum " + enumeration[0] + "." + enumeration[1];
        if (valeur instanceof Type type) return "class " + type.getDescriptor();
        if (valeur instanceof String texte) return '"' + texte.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
        if (valeur != null && valeur.getClass().isArray()) {
            var elements = new ArrayList<String>();
            for (int i = 0; i < Array.getLength(valeur); i++) elements.add(String.valueOf(Array.get(valeur, i)));
            return elements.toString();
        }
        return String.valueOf(valeur);
    }

    /** Noms courts des contraintes pour les messages : {@code @NotNull, @Size}. */
    private static String noms(List<AnnotationSource> annotations) {
        return annotations.stream().map(a -> "@" + simple(Type.getType(a.node().desc).getInternalName())).collect(Collectors.joining(", "));
    }

    /** Nom simple d'une classe à partir de son nom interne : {@code cdad/.../Size$List} donne {@code Size.List}. */
    private static String simple(String internalName) {
        return internalName.substring(internalName.lastIndexOf('/') + 1).replace('$', '.');
    }

    /** Classe lue par nom interne, mise en cache. */
    private ClassNode node(String name) { return cache.computeIfAbsent(name, n -> read(reader.apply(n))); }
    static ClassNode read(byte[] bytes) {
        ClassNode node = new ClassNode(Opcodes.ASM9);
        new ClassReader(Objects.requireNonNull(bytes, "Bytecode source absent")).accept(node, 0);
        return node;
    }
    /** {@code true} si le bytecode est celui d'un DTO annoté {@link CopieContraintes}. */
    static boolean candidat(byte[] bytes) { return find(read(bytes).visibleAnnotations, CONFIGURATION) != null; }
    private static boolean instance(FieldNode field) { return (field.access & (Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC)) == 0; }
    /** {@code true} si la liste contient {@link CopieContraintes.Include} ou {@link CopieContraintes.Exclude}. */
    private static boolean configure(List<AnnotationNode> annotations) { return find(annotations, INCLUDE) != null || find(annotations, EXCLUDE) != null; }
    private static String signature(FieldNode field) { return field.signature == null ? field.desc : field.signature; }
    private static AnnotationNode cloneAnnotation(AnnotationNode annotation) { var copy = new AnnotationNode(annotation.desc); annotation.accept(copy); return copy; }
    static AnnotationNode find(List<AnnotationNode> nodes, String descriptor) { return safe(nodes).stream().filter(a -> a.desc.equals(descriptor)).findFirst().orElse(null); }
    /** Valeur d'un attribut d'annotation ASM ({@code values} alterne clé, valeur), ou {@code null}. */
    static Object value(AnnotationNode annotation, String key) {
        for (int i = 0; annotation.values != null && i < annotation.values.size(); i += 2) if (key.equals(annotation.values.get(i))) return annotation.values.get(i + 1);
        return null;
    }
    private static List<Type> types(AnnotationNode annotation, String key, List<Type> defaults) {
        Object value = value(annotation, key);
        return value instanceof List<?> list ? list.stream().map(Type.class::cast).toList() : defaults;
    }
    private static List<AnnotationNode> safe(List<AnnotationNode> annotations) { return annotations == null ? List.of() : annotations; }
    /** Annotation et sa liste d'origine : visible = rétention RUNTIME, sinon CLASS. */
    private record AnnotationSource(AnnotationNode node, boolean visible) {}
    private static List<AnnotationSource> all(Membre membre) { return combine(membre.visibles(), membre.invisibles()); }
    private static List<AnnotationSource> all(ClassNode type) { return combine(type.visibleAnnotations, type.invisibleAnnotations); }
    private static List<AnnotationSource> combine(List<AnnotationNode> visible, List<AnnotationNode> invisible) {
        var result = new ArrayList<AnnotationSource>();
        safe(visible).forEach(a -> result.add(new AnnotationSource(a, true)));
        safe(invisible).forEach(a -> result.add(new AnnotationSource(a, false)));
        return result;
    }
    private static String digest(Map<String, byte[]> classes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            classes.forEach((name, bytes) -> { digest.update(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)); digest.update(bytes); });
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException error) { throw new IllegalStateException(error); }
    }
    /**
     * Erreur de configuration d'un DTO, à lever avec {@code throw erreur(...)} : le compilateur sait ainsi
     * que le code qui suit n'est pas atteint (une méthode {@code void} qui lève masquerait un oubli de retour).
     */
    private static IllegalArgumentException erreur(String message) { return new IllegalArgumentException(message); }
}
