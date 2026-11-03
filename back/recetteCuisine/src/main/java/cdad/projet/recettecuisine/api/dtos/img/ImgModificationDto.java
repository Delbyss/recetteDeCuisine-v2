package cdad.projet.recettecuisine.api.dtos.img;

import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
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
@CopieContraintes(Img.class)
public class ImgModificationDto extends DtoBase {
    @Positive(message = "L'identifiant du propriétaire doit être positif.")
    @CopieContraintes.Include(sourceField = "proprietaire", only = {NotNull.class})
    private Long proprietaireId;

    private RoleImage role;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.Img
Compilation : 03/11/2026 16:07:43

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    boolean publicAccessible
    String cleFichier
    TypeImage type
    Instant dateCreation
    boolean archive
    boolean proprietaireCoherent

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
