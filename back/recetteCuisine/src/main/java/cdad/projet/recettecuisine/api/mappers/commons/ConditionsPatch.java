package cdad.projet.recettecuisine.api.mappers.commons;

import cdad.projet.recettecuisine.api.dtos.commons.SuiviPresenceChamps;

import org.mapstruct.Condition;
import org.mapstruct.SourcePropertyName;

/**
 * MapStruct : depuis un DTO {@link SuiviPresenceChamps}, un champ n'est recopié que s'il a été envoyé.
 * Absent → l'entité garde sa valeur ; envoyé à {@code null} → effacé (déjà validé avant).
 * À ajouter dans {@code uses} d'un mapper dont le DTO PATCH étend {@code DtoModification}.
 */
public final class ConditionsPatch {
    private ConditionsPatch() {}

    @Condition
    public static boolean estEnvoye(SuiviPresenceChamps source, @SourcePropertyName String champ) {
        return source.estEnvoye(champ);
    }
}
