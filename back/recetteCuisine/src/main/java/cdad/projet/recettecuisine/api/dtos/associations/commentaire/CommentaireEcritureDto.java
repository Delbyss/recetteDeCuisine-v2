package cdad.projet.recettecuisine.api.dtos.associations.commentaire;

import cdad.projet.recettecuisine.persistance.commons.Contraintes;
import cdad.projet.recettecuisine.persistance.entities.associations.Commentaire;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/** POST : le texte seul. La recette vient du chemin et l'auteur est la personne connectée. */
@Getter
@Setter
@CopieContraintes(Commentaire.class)
public class CommentaireEcritureDto {
    /** Obligatoire à l'envoi ; l'entité l'accepte null seulement une fois le commentaire supprimé. */
    @NotNull(message = "Le commentaire est obligatoire.")
    @Pattern(regexp = Contraintes.PLUSIEURS_LIGNES, message = "Le commentaire ne doit pas être vide.")
    private String texte;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.associations.Commentaire
Compilation : 05/11/2026 13:41:01

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    Long id
    Long version
    Personne auteur
    Recette recette
    Instant dateCommentaire
    boolean supprime
    boolean texteCoherent

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
