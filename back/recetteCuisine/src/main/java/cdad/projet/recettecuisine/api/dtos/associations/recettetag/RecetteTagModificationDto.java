package cdad.projet.recettecuisine.api.dtos.associations.recettetag;

import cdad.projet.recettecuisine.api.dtos.commons.DtoVersionnage;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import cdad.projet.recettecuisine.api.config.openapi.GlobalSchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** Contrat PATCH : propriétés facultatives dans le schéma, contraintes métier conservées. */
@GlobalSchema(requiredMode = Schema.RequiredMode.NOT_REQUIRED)
@Getter
@Setter
@CopieContraintes(RecetteTag.class)
public class RecetteTagModificationDto extends DtoVersionnage {
    @Positive(message = "L'identifiant de la recette doit être positif.")
    @CopieContraintes.Include(sourceField = "recette", only = {NotNull.class})
    private Long recetteId;

    @Positive(message = "L'identifiant du tag doit être positif.")
    @CopieContraintes.Include(sourceField = "tag", only = {NotNull.class})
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
