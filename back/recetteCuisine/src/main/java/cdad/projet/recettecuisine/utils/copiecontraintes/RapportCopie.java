package cdad.projet.recettecuisine.utils.copiecontraintes;

import java.util.*;

/**
 * Rapport écrit en commentaire en bas de chaque DTO par {@link LanceurCopieContraintes} : sources, date,
 * attributs source non copiés et attributs DTO sans source (utile pour repérer une faute de nom).
 * Une troisième section, facultative, liste les contraintes posées sur un getter (cas particulier).
 *
 * <p>Ne remplace qu'un rapport complet et reconnu. Un bloc douteux (marqueur seul, texte ajouté à la main)
 * n'est jamais supprimé : ses marqueurs sont préfixés par {@link #INVALID} et un nouveau rapport est ajouté.
 */
public final class RapportCopie {
    public static final String START = "================ RAPPORT DE COPIE ================";
    public static final String END = "============== FIN DU RAPPORT ===================";
    public static final String INVALID = "/!\\ (Rapport invalide : supprimer manuellement ce bloc après vérification) ";
    public static final String SOURCE_UNMATCHED = "--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---";
    public static final String DTO_UNMATCHED = "--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---";
    /** Section facultative, présente seulement si des contraintes ont été posées sur un getter du DTO. */
    public static final String SUR_GETTER = "--- CONTRAINTES POSÉES SUR UN GETTER (cas particulier) ---";
    /**
     * Source après retrait de l'ancien rapport.
     *
     * @param source        texte du fichier sans l'ancien rapport (ou avec ses marqueurs neutralisés)
     * @param invalid       des marqueurs ont été neutralisés
     * @param safeToAppend  le fichier se termine hors commentaire et hors chaîne : on peut ajouter un rapport
     * @param previousBody  corps de l'ancien rapport, ou {@code null}
     */
    public record Prepared(String source, boolean invalid, boolean safeToAppend, String previousBody) {}

    /**
     * Remplace le rapport de {@code source} par {@code body}. Renvoie {@code source} inchangé si seule la date
     * diffère : le fichier n'est pas réécrit, ce qui évite une recompilation inutile.
     */
    public static String refresh(String source, String body) {
        var prepared = prepare(source);
        if (!prepared.safeToAppend()) throw new IllegalArgumentException("Commentaire ou chaîne non fermé : rapport non ajouté.");
        if (prepared.previousBody() != null && withoutDate(prepared.previousBody()).equals(withoutDate(body))) return source;
        String newline = source.contains("\r\n") ? "\r\n" : "\n";
        String separator = prepared.source().endsWith(newline) ? newline : newline + newline;
        return prepared.source() + separator + ("/*\n" + START + "\n" + body + END + "\n*/\n").replace("\n", newline);
    }

    /** Retire le rapport existant s'il est reconnu, sinon neutralise ses marqueurs ; n'ajoute rien. */
    public static Prepared prepare(String source) {
        String newline = source.contains("\r\n") ? "\r\n" : "\n";
        var lines = new ArrayList<>(Arrays.asList(source.split("\\r?\\n", -1)));
        var starts = new ArrayList<Integer>();
        var ends = new ArrayList<Integer>();
        var states = new ArrayList<Integer>();
        int state = 0; // 0 code, 1 commentaire bloc, 2 chaîne, 3 caractère, 4 bloc de texte
        for (int i = 0; i < lines.size(); i++) {
            states.add(state);
            String line = lines.get(i);
            if (state == 0 || state == 1) {
                if (line.equals(START)) starts.add(i);
                if (line.equals(END)) ends.add(i);
            }
            state = scan(line, state);
        }
        if (starts.size() == 1 && ends.size() == 1) {
            int start = starts.getFirst();
            int end = ends.getFirst();
            if (start > 0 && end > start && end + 1 < lines.size()
                    && states.get(start - 1) == 0 && states.get(start) == 1 && states.get(end) == 1
                    && Set.of("/*", "/**").contains(lines.get(start - 1))
                    && lines.get(end + 1).equals("*/") && knownBody(lines.subList(start + 1, end))) {
                String previousBody = String.join("\n", lines.subList(start + 1, end)) + "\n";
                lines.subList(start - 1, end + 2).clear();
                // Retire uniquement la ligne vide ajoutée par notre propre séparation finale.
                if (start >= 2 && lines.get(start - 2).isEmpty()) lines.remove(start - 2);
                return new Prepared(String.join(newline, lines), false, state == 0, previousBody);
            }
        }
        boolean invalid = !starts.isEmpty() || !ends.isEmpty();
        starts.forEach(i -> lines.set(i, INVALID + lines.get(i)));
        ends.forEach(i -> lines.set(i, INVALID + lines.get(i)));
        return new Prepared(String.join(newline, lines), invalid, state == 0, null);
    }

    /** Corps sans la date, pour comparer deux rapports. */
    private static String withoutDate(String body) {
        return body.replace("\r\n", "\n").replaceFirst("(?m)^Compilation : [^\\r\\n]*", "Compilation :");
    }

    /** Vérifie les sections générées : ne supprime pas un commentaire personnel entre les marqueurs. */
    static boolean knownBody(List<String> body) {
        if (body.size() < 6 || !body.get(0).matches("Source : [\\w.$]+(?:, [\\w.$]+)*")
                || !body.get(1).matches("Compilation : \\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}(?::\\d{2})?")) return false;
        int section = 0;
        for (String line : body.subList(2, body.size())) {
            if (line.isEmpty()) continue;
            // Accepte aussi l'ancien format pour migrer les rapports sans doublon ni perte de texte.
            if (section == 0 && Set.of("ATTRIBUTS EXCLUS", SOURCE_UNMATCHED).contains(line)) { section = 1; continue; }
            if (section == 1 && Set.of("NOUVEAUX ATTRIBUTS DÉCLARÉS", DTO_UNMATCHED).contains(line)) { section = 2; continue; }
            if (section == 2 && line.equals(SUR_GETTER)) { section = 3; continue; }
            if (section == 3) {
                if (!line.matches("    [\\w$]+\\(\\) : @[\\w.$]+(?:, @[\\w.$]+)* \\([\\w.$]+\\)")) return false;
                continue;
            }
            if (section == 0 || (!line.equals("    (aucun)") && !line.matches("    [\\w.$<>?, \\[\\]&]+ [\\w$]+"))) return false;
        }
        return section >= 2;
    }

    /**
     * Petit analyseur lexical : les marqueurs écrits dans des chaînes ne sont pas des rapports.
     * États : 0 code, 1 commentaire bloc, 2 chaîne, 3 caractère, 4 bloc de texte.
     *
     * @return état à la fin de la ligne
     */
    static int scan(String line, int state) {
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (state == 1) { if (line.startsWith("*/", i)) { state = 0; i++; } continue; }
            if (state == 4) { if (c == '\\') i++; else if (line.startsWith("\"\"\"", i)) { state = 0; i += 2; } continue; }
            if (state == 2 || state == 3) {
                if (c == '\\') i++;
                else if (c == (state == 2 ? '"' : '\'')) state = 0;
                continue;
            }
            if (line.startsWith("//", i)) break;
            if (line.startsWith("/*", i)) { state = 1; i++; }
            else if (line.startsWith("\"\"\"", i)) { state = 4; i += 2; }
            else if (c == '"') state = 2;
            else if (c == '\'') state = 3;
        }
        return state;
    }
}
