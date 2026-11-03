package cdad.projet.recettecuisine.api.dtos.img;

import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** POST et PUT : attributs éditables et contraintes copiées depuis l’entité. */
@Getter
@Setter
@CopieContraintes(Img.class)
public class ImgEcritureDto extends DtoBase {
    @Positive(message = "L'identifiant du propriétaire doit être positif.")
    @CopieContraintes.Include(sourceField = "proprietaire", only = {NotNull.class})
    private Long proprietaireId;

    private RoleImage role;

    /** Un remplacement complet doit fournir un propriétaire pour une image personnelle. */
    @JsonIgnore
    @AssertTrue(message = "Une image standard doit être système et une image personnelle doit avoir un propriétaire.")
    public boolean isProprietaireCoherent() {
        return role == RoleImage.STANDARD ? proprietaireId == null : role != RoleImage.PERSONNELLE || proprietaireId != null;
    }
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

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
