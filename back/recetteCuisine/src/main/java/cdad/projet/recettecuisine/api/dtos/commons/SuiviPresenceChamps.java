package cdad.projet.recettecuisine.api.dtos.commons;

/**
 * DTO qui retient les champs présents dans le JSON reçu, pour distinguer en PATCH :
 * <ul>
 *   <li>champ absent : ne pas toucher ;</li>
 *   <li>champ envoyé à {@code null} : effacer (ou refuser s'il est obligatoire) ;</li>
 *   <li>champ envoyé avec une valeur : remplacer.</li>
 * </ul>
 * Java n'a qu'un seul « rien » ({@code null}) : sans cette liste, absent et null seraient identiques.
 * <p>Rempli par Jackson ({@code api.jackson.SuiviPresenceChampsJackson}), lu par la validation
 * ({@code api.config.ValidationConfiguration}) et par le mapper ({@code api.mappers.commons.ConditionsPatch}).
 * Chaque objet imbriqué qui implémente cette interface a sa propre liste.
 */
public interface SuiviPresenceChamps {

    /** Appelé par Jackson pour chaque champ lu dans le JSON (nom Java du champ). */
    void noterEnvoye(String champ);

    /** Vrai si le champ figurait dans le JSON reçu, même avec la valeur {@code null}. */
    boolean estEnvoye(String champ);
}
