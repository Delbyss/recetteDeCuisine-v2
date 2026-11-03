package cdad.projet.recettecuisine.api.dtos.associations.recettetag;

import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.api.dtos.commons.DtoVersionnage;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/** POST et PUT : attributs éditables et contraintes copiées depuis l’entité. */
@Getter
@Setter
@CopieContraintes(RecetteTag.class)
public class RecetteTagEcritureDto extends DtoVersionnage {
    @CopieContraintes.Include(sourceField = "recette", only = {NotNull.class})
    @Positive(message = "L'identifiant de la recette doit être positif.")
    private Long recetteId;

    @CopieContraintes.Include(sourceField = "tag", only = {NotNull.class})
    @Positive(message = "L'identifiant du tag doit être positif.")
    private Long tagId;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag
Compilation : 02/11/2026 17:12:45

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    CompositeId2Long id

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
