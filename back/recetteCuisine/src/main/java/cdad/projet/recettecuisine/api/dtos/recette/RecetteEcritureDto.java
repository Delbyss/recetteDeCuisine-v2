package cdad.projet.recettecuisine.api.dtos.recette;

import cdad.projet.recettecuisine.api.dtos.commons.IdPlausible;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.NotNull;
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
    @IdPlausible
    private Long imgId;

    @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Omis : tableau vide en POST/PUT ; null refusé.")
    private List<IngredientRecetteDto> ingredients = new ArrayList<>();

    @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Omis : tableau vide en POST/PUT ; null refusé. Ordres uniques.")
    private List<EtapeRecetteDto> etapes = new ArrayList<>();

    @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Omis : tableau vide en POST/PUT ; null refusé.")
    private List<UstensileRecetteDto> ustensiles = new ArrayList<>();

    @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Noms des tags ; omis : tableau vide en POST/PUT ; null refusé. Tag absent créé.")
    private List<@CopieContraintes.Include(source = Tag.class, sourceField = "nom") String> tags = new ArrayList<>();
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.recette.Recette
Compilation : 24/11/2026 16:38:34

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    Personne auteur
    Instant datePublication
    long nombreVues
    long nombreAvis
    Double noteMoyenne
    double popularite
    List<Avis> avis
    List<Consultation> consultations
    List<Commentaire> commentaires
    List<Favori> favoris

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
