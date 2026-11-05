package cdad.projet.recettecuisine.api.dtos.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/** POST et PUT : attributs éditables et contraintes copiées depuis l’entité. */
@Getter
@Setter
@CopieContraintes(Recette.class)
public class RecetteEcritureDto extends DtoBase implements RecetteContenuDto {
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

    @CopieContraintes.Include(sourceField = "img", only = {NotNull.class})
    @Positive(message = "L'identifiant de l'image doit être positif.")
    private Long imgId;

    @Valid
    @CopieContraintes.Exclude
    @Size(max = Recette.MAX_INGREDIENTS, message = "Pas plus de " + Recette.MAX_INGREDIENTS + " ingrédients par recette.")
    @NotNull(message = "Les ingrédients doivent être un tableau, éventuellement vide.")
    @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Omis : tableau vide en POST/PUT ; null refusé.")
    private List<@NotNull(message = "Un ingrédient ne peut pas être nul.") IngredientRecetteDto> ingredients = new ArrayList<>();

    @Valid
    @CopieContraintes.Exclude
    @Size(max = Recette.MAX_ETAPES, message = "Pas plus de " + Recette.MAX_ETAPES + " étapes par recette.")
    @NotNull(message = "Les étapes doivent être un tableau, éventuellement vide.")
    @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Omis : tableau vide en POST/PUT ; null refusé. Ordres uniques.")
    private List<@NotNull(message = "Une étape ne peut pas être nulle.") EtapeRecetteDto> etapes = new ArrayList<>();

    @Valid
    @CopieContraintes.Exclude
    @Size(max = Recette.MAX_USTENSILES, message = "Pas plus de " + Recette.MAX_USTENSILES + " ustensiles par recette.")
    @NotNull(message = "Les ustensiles doivent être un tableau, éventuellement vide.")
    @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Omis : tableau vide en POST/PUT ; null refusé.")
    private List<@NotNull(message = "Un ustensile ne peut pas être nul.") UstensileRecetteDto> ustensiles = new ArrayList<>();

    @CopieContraintes.Exclude
    @Size(max = Recette.MAX_TAGS, message = "Pas plus de " + Recette.MAX_TAGS + " tags par recette.")
    @NotNull(message = "Les tags doivent être un tableau, éventuellement vide.")
    @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Noms des tags ; omis : tableau vide en POST/PUT ; null refusé. Tag absent créé.")
    private List<@NotNull(message = "Un tag ne peut pas être nul.") String> tags = new ArrayList<>();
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
