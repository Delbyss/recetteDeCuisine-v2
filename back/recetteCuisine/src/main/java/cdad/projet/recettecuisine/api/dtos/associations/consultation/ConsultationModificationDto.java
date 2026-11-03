package cdad.projet.recettecuisine.api.dtos.associations.consultation;

import cdad.projet.recettecuisine.api.dtos.commons.DtoVersionnage;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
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
@CopieContraintes(Consultation.class)
public class ConsultationModificationDto extends DtoVersionnage {
    @Positive(message = "L'identifiant de la personne doit être positif.")
    @CopieContraintes.Include(sourceField = "personne", only = {NotNull.class})
    private Long personneId;

    @Positive(message = "L'identifiant de la recette doit être positif.")
    @CopieContraintes.Include(sourceField = "recette", only = {NotNull.class})
    private Long recetteId;

    @CopieContraintes.Exclude
    private Boolean favori;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.associations.Consultation
Compilation : 02/11/2026 17:12:45

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    CompositeId2Long id
    Instant dateDerniereVue

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
