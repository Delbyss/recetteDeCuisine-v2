package cdad.projet.recettecuisine.utils.copiecontraintes;

import java.net.URLClassLoader;
import java.nio.file.*;
import java.util.*;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Compile de vrais DTO ordinaires, applique la copie puis vérifie annotations, validation et idempotence.
 * Repris de Old ({@code CopieAnnotationsTest}) ; les cas propres aux getters sont dans {@link CopieParGetterTest}.
 */
class CopieContraintesTest extends CompilationFixture {
    @Test
    void copiesConstraintsAndInheritedGenericTypesWithoutCreatingAttributes() throws Exception {
        source("Base", "class Base<T> { @NotNull private T id; }");
        source("Source", """
                class Source extends Base<Long> {
                    private static final int MAX = 150;
                    @NotNull @Size(max = MAX, message = "Maximum " + MAX) private String titre;
                    private String volontairementAbsent;
                }
                """);
        source("Dto", """
                @CopieContraintes(Source.class)
                public class Dto { private Long id; private String titre; private Long auteurId; }
                """);
        compile();
        assertEquals(1, process());
        byte[] first = Files.readAllBytes(classes().resolve("exemple/Dto.class"));
        assertEquals(1, process());
        assertArrayEquals(first, Files.readAllBytes(classes().resolve("exemple/Dto.class")));
        try (var loader = loader()) {
            Class<?> dto = loader.loadClass("exemple.Dto");
            VerificationCopieDemarrage.verifier(dto);
            assertNotNull(dto.getDeclaredField("id").getAnnotation(jakarta.validation.constraints.NotNull.class));
            var rule = dto.getDeclaredField("titre").getAnnotation(jakarta.validation.constraints.Size.class);
            assertEquals(150, rule.max());
            assertEquals("Maximum 150", rule.message());
            assertThrows(NoSuchFieldException.class, () -> dto.getDeclaredField("volontairementAbsent"));
            try (var validator = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
                assertEquals(2, validator.getValidator().validate(dto.getConstructor().newInstance()).size());
            }
        }
        String report = Files.readString(sources().resolve("exemple/Dto.java"));
        assertTrue(report.contains(RapportCopie.SOURCE_UNMATCHED + "\n    String volontairementAbsent"));
        assertTrue(report.contains(RapportCopie.DTO_UNMATCHED + "\n    Long auteurId"));
        assertEquals(1, report.lines().filter(RapportCopie.START::equals).count());
    }

    @Test
    void localRulesReplaceCopiedRulesAndRemovalKeepsLocalAnnotations() throws Exception {
        source("Source", """
                class Source {
                    @NotNull @Size(max = 150) private String titre;
                    @NotNull @Size(max = 500) private String description;
                    @NotNull private String numero;
                }
                """);
        source("Dto", """
                @CopieContraintes(Source.class) public class Dto {
                    @Size(max = 100) private String titre;
                    @CopieContraintes.Include(except = {NotNull.class}) private String description;
                    @CopieContraintes.Exclude @Positive private Long numero;
                }
                """);
        compile(); process();
        try (var loader = loader()) {
            Class<?> dto = loader.loadClass("exemple.Dto");
            assertEquals(100, dto.getDeclaredField("titre").getAnnotation(jakarta.validation.constraints.Size.class).max());
            assertNotNull(dto.getDeclaredField("titre").getAnnotation(jakarta.validation.constraints.NotNull.class));
            assertNull(dto.getDeclaredField("description").getAnnotation(jakarta.validation.constraints.NotNull.class));
            assertNotNull(dto.getDeclaredField("description").getAnnotation(jakarta.validation.constraints.Size.class));
            assertNotNull(dto.getDeclaredField("numero").getAnnotation(jakarta.validation.constraints.Positive.class));
            assertNull(dto.getDeclaredField("numero").getAnnotation(jakarta.validation.constraints.NotNull.class));
        }
    }

    @Test
    void supportsRecordSourcesAndCustomConstraintsWithoutCopyingJsonAnnotations() throws Exception {
        source("RequiredText", """
                @Constraint(validatedBy = {}) @NotBlank
                @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
                @java.lang.annotation.Target({java.lang.annotation.ElementType.FIELD, java.lang.annotation.ElementType.RECORD_COMPONENT})
                public @interface RequiredText {
                    String message() default "Texte obligatoire";
                    Class<?>[] groups() default {};
                    Class<? extends Payload>[] payload() default {};
                }
                """);
        source("Source", """
                record Source(@NotNull @com.fasterxml.jackson.annotation.JsonProperty("nom") String titre,
                    @RequiredText String description) {}
                """);
        source("Dto", """
                @CopieContraintes(Source.class)
                public class Dto { private String titre; private String description; }
                """);
        compile(); process();
        try (var loader = loader()) {
            Class<?> dto = loader.loadClass("exemple.Dto");
            assertNull(dto.getDeclaredField("titre").getAnnotation(com.fasterxml.jackson.annotation.JsonProperty.class));
            assertNotNull(dto.getDeclaredField("titre").getAnnotation(jakarta.validation.constraints.NotNull.class));
            assertTrue(Arrays.stream(dto.getDeclaredField("description").getAnnotations())
                    .anyMatch(a -> a.annotationType().getSimpleName().equals("RequiredText")));
        }
    }

    @Test
    void copiesOnlyConstraintsAndAllowsSeveralExplicitExclusions() throws Exception {
        source("Source", "class Source { @Valid @NotNull @Size(max = 50) @jakarta.persistence.Column(name = \"nom\") private String titre; }");
        source("Dto", """
                @CopieContraintes(Source.class)
                public class Dto { @CopieContraintes.Include(except = {NotNull.class, Size.class}) private String titre; }
                """);
        compile(); process();
        try (var loader = loader()) {
            var field = loader.loadClass("exemple.Dto").getDeclaredField("titre");
            assertNull(field.getAnnotation(jakarta.validation.Valid.class));
            assertNull(field.getAnnotation(jakarta.validation.constraints.NotNull.class));
            assertNull(field.getAnnotation(jakarta.validation.constraints.Size.class));
            assertNull(field.getAnnotation(jakarta.persistence.Column.class));
        }
    }

    @Test
    void repeatableConstraintsAreCopiedAndLocallyReplaceableAsAFamily() throws Exception {
        source("Source", "class Source { @Size(min = 2) @Size(max = 150) private String titre; }");
        source("Dto", "@CopieContraintes(Source.class) public class Dto { private String titre; }");
        compile(); process();
        try (var loader = loader()) {
            var field = loader.loadClass("exemple.Dto").getDeclaredField("titre");
            assertEquals(2, field.getAnnotationsByType(jakarta.validation.constraints.Size.class).length);
        }
        source("Dto", "@CopieContraintes(Source.class) public class Dto { @Size(max = 100) private String titre; }");
        compile(); process();
        try (var loader = loader()) {
            var rules = loader.loadClass("exemple.Dto").getDeclaredField("titre").getAnnotationsByType(jakarta.validation.constraints.Size.class);
            assertEquals(1, rules.length);
            assertEquals(100, rules[0].max());
        }
    }

    @Test
    void rejectsDuplicateSourcesAndImplicitTypeChanges() throws Exception {
        source("Source", "class Source { private String titre; }");
        source("Extra", "record Extra(String titre) {}");
        source("Dto", "@CopieContraintes({Source.class, Extra.class}) public class Dto { private String titre; }");
        compile();
        assertTrue(assertThrows(IllegalArgumentException.class, this::process).getMessage().contains("doublon"));
        source("Dto", "@CopieContraintes(Source.class) public class Dto { private Long titre; }");
        compile();
        assertTrue(assertThrows(IllegalArgumentException.class, this::process).getMessage().contains("Type différent"));
    }

    @Test
    void repeatedBuildReplacesOldCopiesWhenSourceRulesChange() throws Exception {
        source("Source", "class Source { @Size(max = 150) private String titre; }");
        source("Dto", "@CopieContraintes(Source.class) public class Dto { private String titre; }");
        compile(); process();
        source("Source", "class Source { @Size(max = 50) private String titre; }");
        compileOne("Source"); // Ne recompile volontairement pas le DTO.
        try (var loader = loader()) {
            assertThrows(IllegalStateException.class, () -> VerificationCopieDemarrage.verifier(loader.loadClass("exemple.Dto")));
        }
        process();
        try (var loader = loader()) {
            Class<?> dto = loader.loadClass("exemple.Dto");
            VerificationCopieDemarrage.verifier(dto);
            assertEquals(50, dto.getDeclaredField("titre").getAnnotation(jakarta.validation.constraints.Size.class).max());
        }
    }

    @Test
    void verifierRejectsAnUnprocessedDtoAndCorruptReportsArePreserved() throws Exception {
        source("Source", "class Source { @NotNull private String titre; }");
        source("Dto", "@CopieContraintes(Source.class) public class Dto { private String titre; }");
        Path dto = sources().resolve("exemple/Dto.java");
        Files.writeString(dto, Files.readString(dto) + "/*\n" + RapportCopie.START + "\n" + RapportCopie.START
                + "\nTexte à conserver\n" + RapportCopie.END + "\n*/\n");
        compile();
        try (var loader = loader()) {
            assertThrows(IllegalStateException.class, () -> VerificationCopieDemarrage.verifier(loader.loadClass("exemple.Dto")));
        }
        process();
        String report = Files.readString(dto);
        assertTrue(report.contains("Texte à conserver"));
        assertEquals(3, report.lines().filter(l -> l.startsWith(RapportCopie.INVALID)).count());
        assertEquals(1, report.lines().filter(RapportCopie.START::equals).count());
    }

    @Test
    void inheritedDtoAttributesAreCountedWithoutChangingTheirSharedParent() throws Exception {
        source("BaseDto", "class BaseDto<T> { @CopieContraintes.Exclude private T id; @CopieContraintes.Exclude private Long version; }");
        source("Source", "class Source { @NotNull private Long id; private Long version; @NotNull private String titre; }");
        source("OtherSource", "class OtherSource { @Positive private Long id; private Long version; }");
        source("Dto", "@CopieContraintes(Source.class) public class Dto extends BaseDto<Long> { private String titre; }");
        source("OtherDto", "@CopieContraintes(OtherSource.class) public class OtherDto extends BaseDto<Long> {}");
        compile();
        byte[] originalParent = Files.readAllBytes(classes().resolve("exemple/BaseDto.class"));
        assertEquals(2, process());
        assertArrayEquals(originalParent, Files.readAllBytes(classes().resolve("exemple/BaseDto.class")));
        String report = Files.readString(sources().resolve("exemple/Dto.java"));
        assertFalse(report.contains("    Long id"));
        assertFalse(report.contains("    Long version"));
        try (var loader = loader()) {
            Class<?> dto = loader.loadClass("exemple.Dto");
            VerificationCopieDemarrage.verifier(dto);
            VerificationCopieDemarrage.verifier(loader.loadClass("exemple.OtherDto"));
            assertNotNull(dto.getDeclaredField("titre").getAnnotation(jakarta.validation.constraints.NotNull.class));
            assertNull(dto.getSuperclass().getDeclaredField("id").getAnnotation(jakarta.validation.constraints.NotNull.class));
        }
        source("BaseDto", "class BaseDto<T> { @CopieContraintes.Exclude private T id; @CopieContraintes.Exclude private Long version; private String ajout; }");
        compileOne("BaseDto");
        try (var loader = loader()) {
            assertThrows(IllegalStateException.class, () -> VerificationCopieDemarrage.verifier(loader.loadClass("exemple.Dto")));
        }
    }

    @Test
    void overriddenGetterReceivesConstraintsWithoutChangingTheSharedParent() throws Exception {
        source("Source", "class Source { @NotBlank(message = \"Titre obligatoire\") @Size(min = 3, max = 150) private String titre; }");
        source("ZCommun", """
                public abstract class ZCommun {
                    private String titre;
                    public String getTitre() { return titre; }
                    public void setTitre(String titre) { this.titre = titre; }
                }
                """);
        source("AEcriture", """
                @CopieContraintes(Source.class)
                public class AEcriture extends ZCommun {
                    @Override public String getTitre() { return super.getTitre(); }
                }
                """);
        source("Modification", "public class Modification extends ZCommun {}");
        compile();
        assertEquals(1, process());
        byte[] parent = Files.readAllBytes(classes().resolve("exemple/ZCommun.class"));
        byte[] child = Files.readAllBytes(classes().resolve("exemple/AEcriture.class"));
        process();
        assertArrayEquals(parent, Files.readAllBytes(classes().resolve("exemple/ZCommun.class")));
        assertArrayEquals(child, Files.readAllBytes(classes().resolve("exemple/AEcriture.class")));
        try (var loader = loader(); var factory = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
            var common = loader.loadClass("exemple.ZCommun");
            var write = loader.loadClass("exemple.AEcriture");
            var patch = loader.loadClass("exemple.Modification");
            VerificationCopieDemarrage.verifier(common);
            VerificationCopieDemarrage.verifier(write);
            assertEquals(0, write.getDeclaredFields().length);
            assertNull(common.getDeclaredField("titre").getAnnotation(jakarta.validation.constraints.NotBlank.class));
            assertEquals("Titre obligatoire", write.getDeclaredMethod("getTitre")
                    .getAnnotation(jakarta.validation.constraints.NotBlank.class).message());
            var validator = factory.getValidator();
            assertTrue(validator.validate(patch.getConstructor().newInstance()).isEmpty());
            Object input = write.getConstructor().newInstance();
            assertFalse(validator.validate(input).isEmpty());
            write.getMethod("setTitre", String.class).invoke(input, "   ");
            assertFalse(validator.validate(input).isEmpty());
            write.getMethod("setTitre", String.class).invoke(input, "ab");
            assertFalse(validator.validate(input).isEmpty());
            write.getMethod("setTitre", String.class).invoke(input, "Soupe");
            assertTrue(validator.validate(input).isEmpty());
        }
    }

    @Test
    void rejectsSourceSpecificCopyIntoASharedParentInsteadOfSilentlyChangingOtherDtos() throws Exception {
        source("BaseDto", "class BaseDto { private String titre; }");
        source("Source", "class Source { @NotNull private String titre; }");
        source("Dto", "@CopieContraintes(Source.class) public class Dto extends BaseDto {}");
        compile();
        var error = assertThrows(IllegalArgumentException.class, this::process);
        assertTrue(error.getMessage().contains("hérité"));
    }

    @Test
    void explicitModeCopiesOnlyIncludedFieldsAndKeepsLocalConstraints() throws Exception {
        source("Source", "class Source { @NotNull private String titre; @NotNull private String description; }");
        source("Dto", """
                @CopieContraintes(value = Source.class, onlyExplicitlyIncluded = true)
                public class Dto {
                    @CopieContraintes.Include private String titre;
                    @Size(max = 25) private String description;
                }
                """);
        compile(); process();
        try (var loader = loader()) {
            var dto = loader.loadClass("exemple.Dto");
            VerificationCopieDemarrage.verifier(dto);
            assertNotNull(dto.getDeclaredField("titre").getAnnotation(jakarta.validation.constraints.NotNull.class));
            assertNull(dto.getDeclaredField("description").getAnnotation(jakarta.validation.constraints.NotNull.class));
            assertEquals(25, dto.getDeclaredField("description").getAnnotation(jakarta.validation.constraints.Size.class).max());
        }
        // Un changement de mode ne conserve pas les contraintes du mode précédent.
        source("Dto", "@CopieContraintes(Source.class) public class Dto { private String titre; private String description; }");
        compile(); process();
        source("Dto", "@CopieContraintes(value = Source.class, onlyExplicitlyIncluded = true) public class Dto { private String titre; private String description; }");
        compile(); process();
        try (var loader = loader()) {
            assertNull(loader.loadClass("exemple.Dto").getDeclaredField("titre").getAnnotation(jakarta.validation.constraints.NotNull.class));
        }
    }

    @Test
    void renamedRelationsCopyNullabilityAndDisappearFromUnmatchedReports() throws Exception {
        source("Source", "class Source { @NotNull(message = \"Relation obligatoire\") private Object recette; }");
        source("Dto", """
                @CopieContraintes(Source.class) public class Dto {
                    @CopieContraintes.Include(sourceField = "recette", only = {NotNull.class})
                    @Positive private Long recetteId;
                }
                """);
        compile(); process();
        byte[] first = Files.readAllBytes(classes().resolve("exemple/Dto.class"));
        process();
        assertArrayEquals(first, Files.readAllBytes(classes().resolve("exemple/Dto.class")));
        try (var loader = loader(); var factory = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
            Class<?> dto = loader.loadClass("exemple.Dto");
            VerificationCopieDemarrage.verifier(dto);
            var field = dto.getDeclaredField("recetteId");
            assertEquals("Relation obligatoire", field.getAnnotation(jakarta.validation.constraints.NotNull.class).message());
            assertNotNull(field.getAnnotation(jakarta.validation.constraints.Positive.class));
            assertEquals(1, factory.getValidator().validate(dto.getConstructor().newInstance()).size());
        }
        String report = Files.readString(sources().resolve("exemple/Dto.java"));
        assertFalse(report.contains("    Object recette"));
        assertFalse(report.contains("    Long recetteId"));

        source("Source", "class Source { private Object recette; }");
        compileOne("Source"); process();
        try (var loader = loader()) {
            assertNull(loader.loadClass("exemple.Dto").getDeclaredField("recetteId").getAnnotation(jakarta.validation.constraints.NotNull.class));
        }
    }

    @Test
    void explicitExceptionsAndLocalOverridesWorkWithRenamedFields() throws Exception {
        source("Source", "class Source { @NotNull(message = \"Source\") private Object img; @NotNull private String nom; }");
        source("Dto", """
                @CopieContraintes(Source.class) public class Dto {
                    @CopieContraintes.Include(sourceField = "img", except = {NotNull.class}) private Long imgId;
                    @CopieContraintes.Include(sourceField = "nom", only = {NotNull.class})
                    @NotNull(message = "Local") private String pseudo;
                }
                """);
        compile(); process();
        try (var loader = loader()) {
            var dto = loader.loadClass("exemple.Dto");
            assertNull(dto.getDeclaredField("imgId").getAnnotation(jakarta.validation.constraints.NotNull.class));
            assertEquals("Local", dto.getDeclaredField("pseudo").getAnnotation(jakarta.validation.constraints.NotNull.class).message());
        }
    }

    @Test
    void missingIncludeSourceFailsBeforeWritingButUnknownExcludedFieldsAreReported() throws Exception {
        source("Source", "class Source { @NotNull private String titre; }");
        source("Dto", """
                @CopieContraintes(Source.class) public class Dto {
                    @CopieContraintes.Include(sourceField = "inexistant") private String texte;
                }
                """);
        compile();
        byte[] original = Files.readAllBytes(classes().resolve("exemple/Dto.class"));
        var error = assertThrows(IllegalArgumentException.class, this::process);
        assertTrue(error.getMessage().contains("Champ source introuvable : inexistant"));
        assertArrayEquals(original, Files.readAllBytes(classes().resolve("exemple/Dto.class")));
        source("Dto", "@CopieContraintes(Source.class) public class Dto { @CopieContraintes.Include private String texte; }");
        compile();
        assertThrows(IllegalArgumentException.class, this::process);
        source("Dto", """
                @CopieContraintes(Source.class) public class Dto {
                    @CopieContraintes.Exclude private String titre;
                    @CopieContraintes.Exclude private Long nouveau;
                }
                """);
        compile(); process();
        String report = Files.readString(sources().resolve("exemple/Dto.java"));
        assertFalse(report.contains("    String titre"));
        assertTrue(report.contains(RapportCopie.DTO_UNMATCHED + "\n    Long nouveau"));
    }

    @Test
    void rejectsContradictorySelectionsInvalidFiltersAndIncompatibleTypeCopies() throws Exception {
        source("Source", "class Source { @NotNull @Size(max = 50) private String titre; }");
        for (String annotation : List.of(
                "@CopieContraintes.Include @CopieContraintes.Exclude",
                "@CopieContraintes.Include(only = {NotNull.class}, except = {Size.class})",
                "@CopieContraintes.Include(only = {jakarta.persistence.Column.class})",
                "@CopieContraintes.Include(sourceField = \" titre \" )")) {
            source("Dto", "@CopieContraintes(Source.class) public class Dto { " + annotation + " private String titre; }");
            compile();
            assertThrows(IllegalArgumentException.class, this::process, annotation);
        }
        source("Dto", """
                @CopieContraintes(Source.class) public class Dto {
                    @CopieContraintes.Include(sourceField = "titre") private Long titreId;
                }
                """);
        compile();
        assertTrue(assertThrows(IllegalArgumentException.class, this::process).getMessage().contains("Type différent"));
    }

    @Test
    void rejectsUnsupportedIncludeMembersInsteadOfSilentlyIgnoringTheirConfiguration() throws Exception {
        source("Source", "class Source { @NotNull private String titre; }");
        for (String member : List.of(
                "@CopieContraintes.Include private static String titre;",
                "@CopieContraintes.Include public String calculer() { return null; }",
                "@CopieContraintes.Exclude public void setTitre(String titre) { }")) {
            source("Dto", "@CopieContraintes(Source.class) public class Dto { " + member + " }");
            compile();
            assertThrows(IllegalArgumentException.class, this::process, member);
        }
        // V2 : Include sur le getter d'une propriété du DTO est accepté (C5), comme en Bean Validation.
        source("Dto", "@CopieContraintes(Source.class) public class Dto { private String titre; @CopieContraintes.Include public String getTitre() { return titre; } }");
        compile();
        assertEquals(1, process());
    }

    @Test
    void filtersRepeatableConstraintsAsFamiliesIncludingContainerSelections() throws Exception {
        source("Source", "class Source { @NotNull @Size(min = 2) @Size(max = 150) private String titre; }");
        source("Dto", """
                @CopieContraintes(Source.class) public class Dto {
                    @CopieContraintes.Include(only = {Size.List.class}) private String titre;
                }
                """);
        compile(); process();
        try (var loader = loader()) {
            var field = loader.loadClass("exemple.Dto").getDeclaredField("titre");
            assertNull(field.getAnnotation(jakarta.validation.constraints.NotNull.class));
            assertEquals(2, field.getAnnotationsByType(jakarta.validation.constraints.Size.class).length);
        }
        source("Dto", """
                @CopieContraintes(Source.class) public class Dto {
                    @CopieContraintes.Include(except = {Size.class}) private String titre;
                }
                """);
        compile(); process();
        try (var loader = loader()) {
            var field = loader.loadClass("exemple.Dto").getDeclaredField("titre");
            assertNotNull(field.getAnnotation(jakarta.validation.constraints.NotNull.class));
            assertEquals(0, field.getAnnotationsByType(jakarta.validation.constraints.Size.class).length);
        }
    }

    @Test
    void explicitModeAndSourceAliasesApplyToOverriddenGettersWithoutChangingTheirParent() throws Exception {
        source("BaseDto", "public class BaseDto { private String titre; public String getTitre() { return titre; } }");
        source("Source", "class Source { @NotNull private String nom; }");
        source("Dto", """
                @CopieContraintes(value = Source.class, onlyExplicitlyIncluded = true)
                public class Dto extends BaseDto {
                    @Override @CopieContraintes.Include(sourceField = "nom", only = {NotNull.class})
                    public String getTitre() { return super.getTitre(); }
                }
                """);
        compile(); process();
        try (var loader = loader()) {
            var dto = loader.loadClass("exemple.Dto");
            VerificationCopieDemarrage.verifier(dto);
            assertNotNull(dto.getDeclaredMethod("getTitre").getAnnotation(jakarta.validation.constraints.NotNull.class));
            assertNull(dto.getSuperclass().getDeclaredMethod("getTitre").getAnnotation(jakarta.validation.constraints.NotNull.class));
        }
        String report = Files.readString(sources().resolve("exemple/Dto.java"));
        assertFalse(report.contains("    String nom"));
        assertFalse(report.contains("    String titre"));
    }

}

/** Petit projet Java isolé, partagé par les tests de copie et de rechargement. */
abstract class CompilationFixture {
    @TempDir Path project;
    Path sources() { return project.resolve("src"); }
    Path classes() { return project.resolve("classes"); }

    void source(String name, String body) throws Exception {
        Path file = sources().resolve("exemple/" + name + ".java");
        Files.createDirectories(file.getParent());
        Files.writeString(file, """
                package exemple;
                import cdad.projet.recettecuisine.utils.copiecontraintes.*;
                import jakarta.validation.*;
                import jakarta.validation.constraints.*;
                """ + body + "\n");
    }
    void compile() throws Exception {
        try (var files = Files.walk(sources())) { compileFiles(files.filter(p -> p.toString().endsWith(".java")).toList()); }
    }
    void compileOne(String name) throws Exception { compileFiles(List.of(sources().resolve("exemple/" + name + ".java"))); }
    void compileFiles(List<Path> files) throws Exception {
        Files.createDirectories(classes());
        var args = new ArrayList<>(List.of("-proc:none", "-parameters", "-classpath", System.getProperty("java.class.path"), "-d", classes().toString()));
        files.forEach(p -> args.add(p.toString()));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, args.toArray(String[]::new)));
    }
    int process() throws Exception { return LanceurCopieContraintes.traiter(classes(), sources(), getClass().getClassLoader()); }
    URLClassLoader loader() throws Exception { return new URLClassLoader(new java.net.URL[]{classes().toUri().toURL()}, getClass().getClassLoader()); }
}
