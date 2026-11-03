package cdad.projet.recettecuisine.api.dtos.associations.avis;

import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.api.dtos.commons.DtoVersionnage;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/** POST et PUT : attributs éditables et contraintes copiées depuis l’entité. */
@Getter
@Setter
@CopieContraintes(Avis.class)
public class AvisEcritureDto extends DtoVersionnage {
    @CopieContraintes.Include(sourceField = "personne", only = {NotNull.class})
    @Positive(message = "L'identifiant de la personne doit être positif.")
    private Long personneId;

    @CopieContraintes.Include(sourceField = "recette", only = {NotNull.class})
    @Positive(message = "L'identifiant de la recette doit être positif.")
    private Long recetteId;

    private Integer etoiles;

    private String commentaire;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.associations.Avis
Compilation : 02/11/2026 17:12:45

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    CompositeId2Long id
    Instant dateCommentaire

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
