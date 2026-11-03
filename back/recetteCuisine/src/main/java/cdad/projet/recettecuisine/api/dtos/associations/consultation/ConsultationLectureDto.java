package cdad.projet.recettecuisine.api.dtos.associations.consultation;

import cdad.projet.recettecuisine.api.dtos.commons.DtoVersionnage;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** Réponse de l’API, avec la date de dernière vue gérée par le serveur. */
@Getter
@Setter
@CopieContraintes(Consultation.class)
public class ConsultationLectureDto extends DtoVersionnage {
    @Positive(message = "L'identifiant de la personne doit être positif.")
    @CopieContraintes.Include(sourceField = "personne", only = {NotNull.class})
    private Long personneId;

    @Positive(message = "L'identifiant de la recette doit être positif.")
    @CopieContraintes.Include(sourceField = "recette", only = {NotNull.class})
    private Long recetteId;

    @CopieContraintes.Exclude
    private Boolean favori;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private Instant dateDerniereVue;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.associations.Consultation
Compilation : 02/11/2026 17:12:45

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    CompositeId2Long id

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
