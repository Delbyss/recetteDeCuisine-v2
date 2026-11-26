package cdad.projet.recettecuisine.api.dtos.associations.avis;

import cdad.projet.recettecuisine.api.dtos.commons.IdPlausible;
import cdad.projet.recettecuisine.api.dtos.commons.DtoVersionnage;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** Réponse de l’API, avec la date de l'avis gérée par le serveur. */
@Getter
@Setter
@CopieContraintes(Avis.class)
public class AvisLectureDto extends DtoVersionnage {
    @IdPlausible
    @CopieContraintes.Include(sourceField = "personne", only = {NotNull.class})
    private Long personneId;

    @IdPlausible
    @CopieContraintes.Include(sourceField = "recette", only = {NotNull.class})
    private Long recetteId;

    private Integer etoiles;

    private String texte;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private Instant dateAvis;

    /** Pseudo de l'auteur de l'avis : affichage de la liste sans un appel par avis. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String auteurPseudo;

    /** Image de profil de l'auteur (null s'il n'en a pas). */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long auteurImgId;

    /** Fichier de l'image de l'auteur (clé aléatoire), null sans image : le front l'affiche par /images/fichiers/{clé}, sans connexion. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private String auteurImgFichier;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.associations.Avis
Compilation : 26/11/2026 11:16:12

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    CompositeId2Long id

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    String auteurPseudo
    Long auteurImgId
    String auteurImgFichier
============== FIN DU RAPPORT ===================
*/
