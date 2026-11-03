package cdad.projet.recettecuisine.api.dtos.associations.consultation;

import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.api.dtos.commons.DtoVersionnage;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/** POST et PUT : attributs éditables et contraintes copiées depuis l’entité. */
@Getter
@Setter
@CopieContraintes(Consultation.class)
public class ConsultationEcritureDto extends DtoVersionnage {
    @CopieContraintes.Include(sourceField = "personne", only = {NotNull.class})
    @Positive(message = "L'identifiant de la personne doit être positif.")
    private Long personneId;

    @CopieContraintes.Include(sourceField = "recette", only = {NotNull.class})
    @Positive(message = "L'identifiant de la recette doit être positif.")
    private Long recetteId;

    @NotNull(message = "Le statut favori est obligatoire.")
    @CopieContraintes.Exclude // Boolean dans l’API, boolean dans l’entité.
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
