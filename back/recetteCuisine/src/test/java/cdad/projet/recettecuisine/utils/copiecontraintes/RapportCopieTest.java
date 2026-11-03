package cdad.projet.recettecuisine.utils.copiecontraintes;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/** Vérifie que seuls les blocs générés reconnus sont remplacés, sans suppression de texte développeur. */
class RapportCopieTest {
    static final String START = RapportCopie.START;
    static final String END = RapportCopie.END;
    static final String BODY = "Source : exemple.Recette\nCompilation : 19/10/2026 14:32\n\n"
            + "ATTRIBUTS EXCLUS\n    String description\n\nNOUVEAUX ATTRIBUTS DÉCLARÉS\n    Long auteurId\n";

    @ParameterizedTest
    @ValueSource(strings = {"/*", "/**"})
    void replacesOneWholeReportAndDoesNotAccumulateBlankLines(String opening) {
        String original = "class Exemple {}\n\n" + opening + "\n" + START + "\n" + BODY + END + "\n*/\n";
        String next = RapportCopie.refresh(original, BODY);
        assertEquals(1, next.lines().filter(START::equals).count());
        assertFalse(next.contains(RapportCopie.INVALID));
        assertEquals(next, RapportCopie.refresh(next, BODY));
    }

    @Test
    void preservesTheSourceWhenOnlyTheCompilationDateChanges() {
        String original = RapportCopie.refresh("class Exemple {}\r\n", BODY);
        String later = BODY.replace("19/10/2026 14:32", "20/10/2026 09:45:18");
        assertEquals(original, RapportCopie.refresh(original, later));
        String changed = RapportCopie.refresh(original, later.replace("String description", "Long autre"));
        assertTrue(changed.contains("20/10/2026 09:45:18"));
        assertTrue(changed.contains("Long autre"));
        assertFalse(changed.contains("String description"));
    }

    @Test
    void migratesLegacyReportsAndRecognizesEmptySectionsWithoutAccumulatingBlocks() {
        String original = "class Exemple {}\n\n/*\n" + START + "\n" + BODY + END + "\n*/\n";
        String body = "Source : exemple.Recette\nCompilation : 22/10/2026 14:32\n\n"
                + RapportCopie.SOURCE_UNMATCHED + "\n    (aucun)\n\n"
                + RapportCopie.DTO_UNMATCHED + "\n    Long auteurId\n";
        String migrated = RapportCopie.refresh(original, body);
        assertFalse(migrated.contains("ATTRIBUTS EXCLUS"));
        assertFalse(migrated.contains(RapportCopie.INVALID));
        assertEquals(1, migrated.lines().filter(START::equals).count());
        assertEquals(migrated, RapportCopie.refresh(migrated, body));
    }

    @Test
    void neutralizesEveryExactMarkerWhenCountsDifferFromOneEach() {
        for (String markers : List.of(START + "\n" + START + "\n" + END,
                START + "\n" + END + "\n" + END, START + "\n" + END + "\n" + START + "\n" + END,
                START, END)) {
            String old = "class Exemple {}\n/*\n" + markers + "\nTexte personnel\n*/\n";
            String next = RapportCopie.refresh(old, BODY);
            assertTrue(next.contains("Texte personnel"));
            assertEquals(markers.lines().count(), next.lines().filter(l -> l.startsWith(RapportCopie.INVALID)).count());
            assertEquals(1, next.lines().filter(START::equals).count());
            assertEquals(1, next.lines().filter(END::equals).count());
            assertEquals(next, RapportCopie.refresh(next, BODY));
        }
    }

    @Test
    void preservesAndNeutralizesSeveralCompleteReports() {
        String block = "/*\n" + START + "\n" + BODY + END + "\n*/\n";
        String result = RapportCopie.refresh("class Exemple {}\n" + block + block, BODY);
        assertEquals(4, result.lines().filter(l -> l.startsWith(RapportCopie.INVALID)).count());
        assertEquals(3, result.lines().filter(l -> l.equals("Source : exemple.Recette")).count());
    }

    @Test
    void neverDeletesModifiedMarkersOrPersonalComments() {
        String personal = "class Exemple {}\n/*\n" + START + "x\nTexte du dev\n" + END + "x\n*/\n";
        assertTrue(RapportCopie.refresh(personal, BODY).startsWith(personal));
        String suspicious = "/*\n" + START + "\n" + BODY + "Texte ajouté par le dev\n" + END + "\n*/\n";
        String next = RapportCopie.refresh(suspicious, BODY);
        assertTrue(next.contains("Texte ajouté par le dev"));
        assertEquals(2, next.lines().filter(l -> l.startsWith(RapportCopie.INVALID)).count());
    }

    @Test
    void doesNotJoinMarkersAcrossCommentsOrDeleteCodeBetweenThem() {
        String original = "/*\n" + START + "\n*/\nclass Exemple {}\n/*\n" + END + "\n*/\n";
        String next = RapportCopie.refresh(original, BODY);
        assertTrue(next.contains("class Exemple {}"));
        assertEquals(2, next.lines().filter(l -> l.startsWith(RapportCopie.INVALID)).count());
    }

    @Test
    void ignoresMarkersInsideTextBlocksAndPreservesCrLf() {
        String code = "class Exemple { String texte = \"\"\"\n" + START + "\n" + END + "\n\"\"\"; }\n";
        assertTrue(RapportCopie.refresh(code, BODY).startsWith(code));
        String once = RapportCopie.refresh("class Exemple {}\r\n", BODY);
        assertFalse(once.replace("\r\n", "").contains("\n"));
        assertEquals(once, RapportCopie.refresh(once, BODY));
    }

    @Test
    void missingOpeningPreventsDeletionAndMissingClosurePreventsAppending() {
        String missingOpening = "class Exemple {}\n" + START + "\n" + BODY + END + "\n*/\n";
        var prepared = RapportCopie.prepare(missingOpening);
        assertTrue(prepared.invalid());
        assertTrue(prepared.source().contains("class Exemple {}"));
        assertTrue(prepared.source().contains(BODY));
        String missingClosure = "class Exemple {}\n/*\n" + START + "\n" + BODY + END;
        prepared = RapportCopie.prepare(missingClosure);
        assertFalse(prepared.safeToAppend());
        assertTrue(prepared.source().contains(BODY));
        assertThrows(IllegalArgumentException.class, () -> RapportCopie.refresh(missingClosure, BODY));
    }
}
