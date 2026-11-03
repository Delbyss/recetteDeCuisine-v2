package cdad.projet.recettecuisine.utils.copiecontraintes;

import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Point d'entrée de la copie, lancé par Maven ({@code exec-maven-plugin}, phase {@code process-classes},
 * voir {@code pom.xml}) juste après javac et MapStruct.
 *
 * <p>Déroulé : parcourt {@code target/classes}, confie chaque DTO annoté {@link CopieContraintes}
 * à {@link MoteurCopieContraintes}, calcule le rapport via {@link RapportCopie}, puis écrit tout
 * à la fin (aucune écriture partielle si un DTO est en erreur). Écrit enfin {@code .reloadtrigger}
 * pour que DevTools redémarre une seule fois, après la copie.
 */
public final class LanceurCopieContraintes {
    static final String RESTART_TRIGGER = ".reloadtrigger";
    private LanceurCopieContraintes() {}

    public static void main(String[] args) throws IOException {
        if (args.length != 2) throw new IllegalArgumentException("Usage : LanceurCopieContraintes <classes> <sources Java>");
        int count = traiter(Path.of(args[0]), Path.of(args[1]), Thread.currentThread().getContextClassLoader());
        System.out.println("CopieContraintes : " + count + " DTO traités, contraintes et rapports actualisés.");
    }

    /**
     * Copie les contraintes de tous les DTO puis actualise leurs rapports source.
     *
     * @param classes      répertoire du bytecode compilé ({@code target/classes})
     * @param sources      racine des sources Java, pour écrire le rapport en bas de chaque DTO
     * @param dependencies chargeur donnant accès au bytecode des dépendances (annotations Jakarta…)
     * @return nombre de DTO traités
     * @throws IllegalArgumentException configuration invalide d'un DTO : rien n'est écrit
     */
    public static int traiter(Path classes, Path sources, ClassLoader dependencies) throws IOException {
        classes = classes.toAbsolutePath().normalize();
        sources = sources.toAbsolutePath().normalize();
        if (!Files.isDirectory(classes, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Répertoire de classes absent : " + classes);
        var outputs = new LinkedHashMap<Path, byte[]>();
        var originalReader = lecteur(classes, dependencies);
        Path outputDirectory = classes;
        java.util.function.Function<String, byte[]> reader = name -> {
            byte[] planned = outputs.get(outputDirectory.resolve(name + ".class"));
            return planned == null ? originalReader.apply(name) : planned;
        };
        var engine = new MoteurCopieContraintes(reader);
        var reports = new LinkedHashMap<Path, String>();
        try (var paths = Files.walk(classes)) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".class")
                    && Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
                    .sorted(Comparator.comparingInt((Path p) -> profondeur(lire(p), originalReader)).thenComparing(Path::toString)).toList()) {
                byte[] original = Files.readAllBytes(path);
                if (!MoteurCopieContraintes.candidat(original)) continue;
                String name = MoteurCopieContraintes.read(original).name;
                if (name.contains("$")) throw new IllegalArgumentException("DTO imbriqué non pris en charge : " + name);
                var result = engine.copier(original);
                outputs.put(path, result.bytecode());
                Path java = sources.resolve(name + ".java").normalize();
                if (!java.startsWith(sources) || !Files.isRegularFile(java, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IOException("Source du DTO introuvable ou symbolique : " + java);
                }
                String body = "Source : " + String.join(", ", result.sources()) + "\nCompilation : "
                        + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))
                        + "\n\n" + RapportCopie.SOURCE_UNMATCHED + "\n" + lignes(result.nonPrisEnCompte())
                        + "\n" + RapportCopie.DTO_UNMATCHED + "\n" + lignes(result.nouveaux())
                        + (result.surGetter().isEmpty() ? "" : "\n" + RapportCopie.SUR_GETTER + "\n" + lignes(result.surGetter()));
                result.surGetter().forEach(ligne -> System.out.println("(i) CopieContraintes, cas particulier sur getter : "
                        + name.substring(name.lastIndexOf('/') + 1) + "." + ligne));
                reports.put(java, RapportCopie.refresh(Files.readString(java), body));
            }
        }
        for (var entry : outputs.entrySet()) ecrire(entry.getKey(), entry.getValue());
        for (var entry : reports.entrySet()) ecrire(entry.getKey(), entry.getValue().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        signalerCompilationTerminee(classes);
        return outputs.size();
    }

    /**
     * Profondeur d'héritage d'une classe (0 = hérite d'Object). Sert à traiter un DTO parent avant
     * ses enfants : l'empreinte d'un enfant inclut alors le bytecode final de son parent.
     */
    private static int profondeur(byte[] bytes, java.util.function.Function<String, byte[]> reader) {
        String parent = MoteurCopieContraintes.read(bytes).superName;
        return parent == null || parent.equals("java/lang/Object") ? 0 : 1 + profondeur(reader.apply(parent), reader);
    }

    private static byte[] lire(Path path) {
        try { return Files.readAllBytes(path); }
        catch (IOException error) { throw new UncheckedIOException(error); }
    }

    /**
     * Autorise DevTools à redémarrer seulement après la copie complète des annotations.
     * L'empreinte porte sur les classes et ressources finales : une recompilation identique
     * ne modifie pas le signal, même si javac a changé les dates des fichiers.
     */
    static void signalerCompilationTerminee(Path classes) throws IOException {
        final MessageDigest digest;
        try { digest = MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
        try (var paths = Files.walk(classes)) {
            for (Path path : paths.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS)
                    && !p.getFileName().toString().equals(RESTART_TRIGGER)
                    && !p.getFileName().toString().startsWith(".copie-")).sorted().toList()) {
                digest.update(classes.relativize(path).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                digest.update((byte) 0);
                try (var input = new java.security.DigestInputStream(Files.newInputStream(path), digest)) {
                    input.transferTo(OutputStream.nullOutputStream());
                }
            }
        }
        ecrire(classes.resolve(RESTART_TRIGGER), HexFormat.of().formatHex(digest.digest()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    /**
     * Lecteur de bytecode par nom interne ({@code cdad/.../Recette}) : cherche dans {@code classes},
     * puis dans les dépendances. Ne charge aucune classe : aucune entité n'est instanciée.
     */
    static java.util.function.Function<String, byte[]> lecteur(Path classes, ClassLoader dependencies) {
        return name -> {
            try {
                Path local = classes.resolve(name + ".class").normalize();
                if (!local.startsWith(classes)) throw new IllegalArgumentException("Nom de classe invalide : " + name);
                if (Files.isRegularFile(local, LinkOption.NOFOLLOW_LINKS)) return Files.readAllBytes(local);
                try (var stream = dependencies.getResourceAsStream(name + ".class")) {
                    if (stream == null) throw new IllegalArgumentException("Classe nécessaire introuvable : " + name);
                    return stream.readAllBytes();
                }
            } catch (IOException error) { throw new UncheckedIOException(error); }
        };
    }

    /** Une ligne indentée par attribut, ou {@code (aucun)}, pour une section du rapport. */
    private static String lignes(List<String> attributes) {
        if (attributes.isEmpty()) return "    (aucun)\n";
        return attributes.stream().map(a -> "    " + a + "\n").collect(java.util.stream.Collectors.joining());
    }

    /** Écriture atomique, uniquement si nécessaire, en conservant les permissions des fichiers existants. */
    static void ecrire(Path path, byte[] bytes) throws IOException {
        if (Files.isSymbolicLink(path)) throw new IOException("Fichier symbolique refusé : " + path);
        if (Files.exists(path) && Arrays.equals(Files.readAllBytes(path), bytes)) return;
        Path temporary = Files.createTempFile(path.getParent(), ".copie-", ".tmp");
        try {
            Files.write(temporary, bytes);
            if (Files.exists(path)) {
                try { Files.setPosixFilePermissions(temporary, Files.getPosixFilePermissions(path)); }
                catch (UnsupportedOperationException ignored) { /* Système sans permissions POSIX. */ }
            }
            Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temporary); }
    }
}
