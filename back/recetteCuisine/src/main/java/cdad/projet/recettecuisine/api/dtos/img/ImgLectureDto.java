package cdad.projet.recettecuisine.api.dtos.img;

import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.persistance.enums.TypeImage;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** Réponse de l’API, avec les attributs gérés par le serveur. */
@Getter
@Setter
@CopieContraintes(Img.class)
public class ImgLectureDto extends DtoBase {
    @Positive(message = "L'identifiant du propriétaire doit être positif.")
    @CopieContraintes.Include(sourceField = "proprietaire", only = {NotNull.class})
    private Long proprietaireId;

    private RoleImage role;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private boolean publicAccessible;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private TypeImage type;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private Instant dateCreation;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private boolean archive;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.Img
Compilation : 03/11/2026 14:45:52

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    String cleFichier
    boolean proprietaireCoherent

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
