package cdad.projet.recettecuisine.api.dtos.recette;

import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import cdad.projet.recettecuisine.api.config.openapi.GlobalSchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import jakarta.validation.Valid;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Contrat PATCH : propriétés facultatives dans le schéma, contraintes métier conservées. */
@GlobalSchema(requiredMode = Schema.RequiredMode.NOT_REQUIRED)
@Getter
@Setter
@CopieContraintes(Recette.class)
public class RecetteModificationDto extends DtoBase implements RecetteContenuDto {
    private String titre;

    private String description;

    private Categorie categorie;

    @NotNull(message = "L'état de la recette est obligatoire.")
    private EtatRecette etat;

    private Integer preparationMinutes;

    private Integer cuissonMinutes;

    private Integer reposMinutes;

    private Integer portions;

    private String conseils;

    @Positive(message = "L'identifiant de l'image doit être positif.")
    @CopieContraintes.Include(sourceField = "img", only = {NotNull.class})
    private Long imgId;

    @Valid
    @CopieContraintes.Exclude
    @Size(max = Recette.MAX_INGREDIENTS, message = "Pas plus de " + Recette.MAX_INGREDIENTS + " ingrédients par recette.")
    @NotNull(message = "Les ingrédients doivent être un tableau, éventuellement vide.")
    private List<@NotNull(message = "Un ingrédient ne peut pas être nul.") IngredientRecetteDto> ingredients;

    @Valid
    @CopieContraintes.Exclude
    @Size(max = Recette.MAX_ETAPES, message = "Pas plus de " + Recette.MAX_ETAPES + " étapes par recette.")
    @NotNull(message = "Les étapes doivent être un tableau, éventuellement vide.")
    private List<@NotNull(message = "Une étape ne peut pas être nulle.") EtapeRecetteDto> etapes;

    @Valid
    @CopieContraintes.Exclude
    @Size(max = Recette.MAX_USTENSILES, message = "Pas plus de " + Recette.MAX_USTENSILES + " ustensiles par recette.")
    @NotNull(message = "Les ustensiles doivent être un tableau, éventuellement vide.")
    private List<@NotNull(message = "Un ustensile ne peut pas être nul.") UstensileRecetteDto> ustensiles;

    @CopieContraintes.Exclude
    @Size(max = Recette.MAX_TAGS, message = "Pas plus de " + Recette.MAX_TAGS + " tags par recette.")
    @NotNull(message = "Les tags doivent être un tableau, éventuellement vide.")
    private List<@NotNull(message = "Un tag ne peut pas être nul.") String> tags;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.recette.Recette
Compilation : 05/11/2026 14:16:11

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    Personne auteur
    Instant datePublication
    long nombreVues
    long nombreAvis
    Double noteMoyenne
    List<Avis> avis
    List<Consultation> consultations
    List<Commentaire> commentaires
    List<Favori> favoris

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
