package cdad.projet.recettecuisine.persistance.commons;

/**
 * Motifs partagés des textes, compris de la même façon par Java (@Pattern) et par le front (doc OpenAPI, Zod).
 * <p>
 * Remplacent @NotBlank (11/2026) : swagger-core le traduit mal dans la doc OpenAPI (issue #5339 : un @Size sans min
 * efface son minLength). Forme utilisée : @NotNull + @Size(min = 1, max = …) + @Pattern(regexp = UNE_LIGNE ou
 * PLUSIEURS_LIGNES).
 * <p>
 * Les textes reçus en JSON sont déjà nettoyés (TexteNettoye) : bords sans espaces, vide → null, lignes vides limitées.
 */
public final class Contraintes {
    private Contraintes() {}

    /** Une seule ligne, avec au moins un caractère visible : « . » refuse le retour à la ligne. */
    public static final String UNE_LIGNE = "^.*\\S.*$";

    /** Plusieurs lignes permises, avec au moins un caractère visible : [\s\S] = n'importe quel caractère. */
    public static final String PLUSIEURS_LIGNES = "^[\\s\\S]*\\S[\\s\\S]*$";
}
