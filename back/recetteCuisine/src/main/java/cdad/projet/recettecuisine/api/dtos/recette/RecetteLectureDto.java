package cdad.projet.recettecuisine.api.dtos.recette;

import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.api.dtos.recette.tag.TagLectureDto;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Réponse de l’API, avec les attributs gérés par le serveur. */
@Getter
@Setter
@CopieContraintes(Recette.class)
public class RecetteLectureDto extends DtoBase {
    private String titre;

    private String description;

    private Categorie categorie;

    private EtatRecette etat;

    private Integer preparationMinutes;

    private Integer cuissonMinutes;

    private Integer reposMinutes;

    private Integer portions;

    private String conseils;

    @Positive(message = "L'identifiant de l'auteur doit être positif.")
    @CopieContraintes.Include(sourceField = "auteur", only = {NotNull.class})
    private Long auteurId;

    /** Pseudo et image de l'auteur : affichage « par Bob » sans un appel par recette. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private String auteurPseudo;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private Long auteurImgId;

    @Positive(message = "L'identifiant de l'image doit être positif.")
    @CopieContraintes.Include(sourceField = "img", only = {NotNull.class})
    private Long imgId;

    @CopieContraintes.Exclude
    private List<IngredientRecetteDto> ingredients;

    @CopieContraintes.Exclude
    private List<EtapeRecetteDto> etapes;

    @CopieContraintes.Exclude
    private List<UstensileRecetteDto> ustensiles;

    @CopieContraintes.Exclude
    private List<TagLectureDto> tags;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private Instant datePublication;

    /** Nombre de personnes différentes qui ont regardé la recette. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private long nombreVues;

    /** Nombre d'avis reçus. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private long nombreAvis;

    /** Moyenne des étoiles (une décimale), null sans avis. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Double noteMoyenne;

}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.recette.Recette
Compilation : 05/11/2026 14:29:57

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    List<Avis> avis
    List<Consultation> consultations
    List<Commentaire> commentaires
    List<Favori> favoris

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    String auteurPseudo
    Long auteurImgId
============== FIN DU RAPPORT ===================
*/
