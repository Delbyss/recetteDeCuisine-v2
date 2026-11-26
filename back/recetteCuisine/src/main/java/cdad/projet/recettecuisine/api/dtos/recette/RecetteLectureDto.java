package cdad.projet.recettecuisine.api.dtos.recette;

import cdad.projet.recettecuisine.api.dtos.commons.IdPlausible;
import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.api.dtos.recette.tag.TagLectureDto;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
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

    @IdPlausible
    @CopieContraintes.Include(sourceField = "auteur", only = {NotNull.class})
    private Long auteurId;

    /** Pseudo et image de l'auteur : affichage « par Bob » sans un appel par recette. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private String auteurPseudo;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private Long auteurImgId;

    /** Fichier de l'image de l'auteur (clé aléatoire), null sans image : le front l'affiche par /images/fichiers/{clé}, sans connexion. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private String auteurImgFichier;

    @IdPlausible
    @CopieContraintes.Include(sourceField = "img", only = {NotNull.class})
    private Long imgId;

    /** Fichier de l'image de la recette (clé aléatoire), null sans image : le front l'affiche par /images/fichiers/{clé}, sans connexion. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private String imgFichier;

    private List<IngredientRecetteDto> ingredients;

    private List<EtapeRecetteDto> etapes;

    private List<UstensileRecetteDto> ustensiles;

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

    /** Dans mes favoris ; false si personne n'est connecté. Rempli par le contrôleur, pas le mapper. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private boolean favori;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.recette.Recette
Compilation : 26/11/2026 11:16:12

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    double popularite
    List<Avis> avis
    List<Consultation> consultations
    List<Commentaire> commentaires
    List<Favori> favoris

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    String auteurPseudo
    Long auteurImgId
    String auteurImgFichier
    String imgFichier
    boolean favori
============== FIN DU RAPPORT ===================
*/
