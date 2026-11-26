package cdad.projet.recettecuisine.api.dtos.img;

import cdad.projet.recettecuisine.api.dtos.commons.IdPlausible;
import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.persistance.enums.TypeImage;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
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
    @IdPlausible
    @CopieContraintes.Include(sourceField = "proprietaire", only = {NotNull.class})
    private Long proprietaireId;

    private RoleImage role;

    /** Utilisée par une recette ou un profil : ne peut pas être supprimée tant que c'est le cas. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private boolean utilisee;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private TypeImage type;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private Instant dateCreation;

    /** Clé aléatoire du fichier : le front l'affiche par /images/fichiers/{clé}, sans connexion. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private String fichier;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.Img
Compilation : 26/11/2026 11:16:12

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    String cleFichier
    boolean proprietaireCoherent

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    String fichier
============== FIN DU RAPPORT ===================
*/
