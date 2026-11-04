package cdad.projet.recettecuisine.api.dtos.associations.avis;

import cdad.projet.recettecuisine.api.dtos.commons.DtoVersionnage;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** Réponse de l’API, avec la date du commentaire gérée par le serveur. */
@Getter
@Setter
@CopieContraintes(Avis.class)
public class AvisLectureDto extends DtoVersionnage {
    @Positive(message = "L'identifiant de la personne doit être positif.")
    @CopieContraintes.Include(sourceField = "personne", only = {NotNull.class})
    private Long personneId;

    @Positive(message = "L'identifiant de la recette doit être positif.")
    @CopieContraintes.Include(sourceField = "recette", only = {NotNull.class})
    private Long recetteId;

    private Integer etoiles;

    private String commentaire;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private Instant dateCommentaire;

    /** Pseudo de l'auteur de l'avis : affichage de la liste sans un appel par avis. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String auteurPseudo;

    /** Image de profil de l'auteur (null s'il n'en a pas) : le front charge /images/{id}/fichier/. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long auteurImgId;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.associations.Avis
Compilation : 04/11/2026 16:23:20

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    CompositeId2Long id

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    String auteurPseudo
    Long auteurImgId
============== FIN DU RAPPORT ===================
*/
