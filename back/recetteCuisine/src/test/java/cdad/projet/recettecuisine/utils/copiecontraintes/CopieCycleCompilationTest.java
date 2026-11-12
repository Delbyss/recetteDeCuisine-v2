package cdad.projet.recettecuisine.utils.copiecontraintes;

import jakarta.validation.Validation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Régressions du cycle réel : génération, recopie et échec avant toute écriture. */
class CopieCycleCompilationTest extends CompilationFixture {
    @Test
    void valideUnDtoAvecDesGettersEtSettersGeneresParLombok() throws Exception {
        source("Source", "@lombok.Getter class Source { @NotNull @Size(min = 3, max = 5) private String titre; }");
        source("Dto", "@lombok.Getter @lombok.Setter @CopieContraintes(Source.class) public class Dto { private String titre; }");
        compileWithLombok();
        assertEquals(1, process());
        try (var loader = loader(); var factory = Validation.buildDefaultValidatorFactory()) {
            var dto = loader.loadClass("exemple.Dto");
            VerificationCopieDemarrage.verifier(dto);
            var valeur = dto.getConstructor().newInstance();
            var setter = dto.getMethod("setTitre", String.class);
            var validator = factory.getValidator();
            assertEquals(1, validator.validate(valeur).size());
            for (String titre : List.of("ab", "abcdef")) {
                setter.invoke(valeur, titre);
                var violations = validator.validate(valeur);
                assertEquals(1, violations.size());
                assertEquals("titre", violations.iterator().next().getPropertyPath().toString());
            }
            for (String titre : List.of("abc", "abcde")) {
                setter.invoke(valeur, titre);
                assertEquals(titre, dto.getMethod("getTitre").invoke(valeur));
                assertTrue(validator.validate(valeur).isEmpty());
            }
        }
    }

    @Test
    void retirerUneRegleSourceSansRecompilerLeDtoConserveLaRegleLocale() throws Exception {
        source("Source", "class Source { @NotNull @Size(max = 5) private String titre; }");
        source("Dto", "@CopieContraintes(Source.class) public class Dto { @Size(max = 9) public String titre; }");
        compile(); process();
        source("Source", "class Source { private String titre; }");
        compileOne("Source");
        process();
        try (var loader = loader(); var factory = Validation.buildDefaultValidatorFactory()) {
            var dto = loader.loadClass("exemple.Dto");
            var field = dto.getField("titre");
            assertNull(field.getAnnotation(NotNull.class));
            assertEquals(9, field.getAnnotation(Size.class).max());
            VerificationCopieDemarrage.verifier(dto);
            var valeur = dto.getConstructor().newInstance();
            assertTrue(factory.getValidator().validate(valeur).isEmpty());
            field.set(valeur, "1234567890");
            assertEquals(1, factory.getValidator().validate(valeur).size());
        }
    }

    @Test
    void refuseUnRecordCibleSansEcrireSaClasseNiSonSource() throws Exception {
        source("Source", "class Source { @NotNull private String titre; }");
        source("Dto", "@CopieContraintes(Source.class) public record Dto(String titre) {}");
        compile();
        var classe = Files.readAllBytes(classes().resolve("exemple/Dto.class"));
        var texte = Files.readString(sources().resolve("exemple/Dto.java"));
        var error = assertThrows(IllegalArgumentException.class, this::process);
        assertTrue(error.getMessage().contains("classe mutable"));
        assertArrayEquals(classe, Files.readAllBytes(classes().resolve("exemple/Dto.class")));
        assertEquals(texte, Files.readString(sources().resolve("exemple/Dto.java")));
        assertFalse(Files.exists(classes().resolve(LanceurCopieContraintes.RESTART_TRIGGER)));
    }

    @Test
    void uneErreurDansLeSecondDtoNecritAucunDesResultatsPrepares() throws Exception {
        source("Source", "class Source { @Size(max = 5) private String titre; }");
        source("ADto", "@CopieContraintes(Source.class) public class ADto { private String titre; }");
        source("ZDto", "@CopieContraintes(Source.class) public class ZDto { private String titre; }");
        compile(); process();
        source("Source", "class Source { @Size(max = 9) private String titre; }");
        compileOne("Source");
        source("ZDto", "@CopieContraintes(Source.class) public class ZDto { private Long titre; }");
        compileOne("ZDto");
        var fichiers = List.of(classes().resolve("exemple/ADto.class"), classes().resolve("exemple/ZDto.class"),
                sources().resolve("exemple/ADto.java"), sources().resolve("exemple/ZDto.java"),
                classes().resolve(LanceurCopieContraintes.RESTART_TRIGGER));
        var avant = new LinkedHashMap<java.nio.file.Path, byte[]>();
        for (var fichier : fichiers) avant.put(fichier, Files.readAllBytes(fichier));
        assertThrows(IllegalArgumentException.class, this::process);
        for (var fichier : fichiers) assertArrayEquals(avant.get(fichier), Files.readAllBytes(fichier), fichier.toString());
    }

    @Test
    void leRapportEtLeBytecodeRestentStablesEnsembleApresUneCopieOrdinaire() throws Exception {
        source("Source", "class Source { @NotNull private String titre; }");
        source("Dto", "@CopieContraintes(Source.class) public class Dto { private String titre; }");
        compile(); process();
        var classe = Files.readAllBytes(classes().resolve("exemple/Dto.class"));
        var texte = Files.readString(sources().resolve("exemple/Dto.java"));
        process();
        assertArrayEquals(classe, Files.readAllBytes(classes().resolve("exemple/Dto.class")));
        assertEquals(texte, Files.readString(sources().resolve("exemple/Dto.java")));
        assertEquals(1, texte.lines().filter(RapportCopie.START::equals).count());
    }
}
