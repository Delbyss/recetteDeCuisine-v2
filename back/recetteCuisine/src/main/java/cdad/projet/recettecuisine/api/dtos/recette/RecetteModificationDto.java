package cdad.projet.recettecuisine.api.dtos.recette;

import cdad.projet.recettecuisine.api.dtos.commons.IdPlausible;
import cdad.projet.recettecuisine.api.dtos.commons.DtoModification;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import jakarta.validation.constraints.NotNull;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import cdad.projet.recettecuisine.api.config.documentation.GlobalSchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Contrat PATCH : propriétés facultatives dans le schéma, contraintes métier conservées.
 * Retient les champs envoyés (DtoModification) : seuls ceux-là sont validés puis recopiés dans l'entité.
 */
@GlobalSchema(requiredMode = Schema.RequiredMode.NOT_REQUIRED)
@Getter
@Setter
@CopieContraintes(Recette.class)
public class RecetteModificationDto extends DtoModification implements RecetteContenuDto {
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

    @IdPlausible
    @CopieContraintes.Include(sourceField = "img", only = {NotNull.class})
    private Long imgId;

    private List<IngredientRecetteDto> ingredients;

    private List<EtapeRecetteDto> etapes;

    private List<UstensileRecetteDto> ustensiles;

    private List<@CopieContraintes.Include(source = Tag.class, sourceField = "nom") String> tags;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.recette.Recette
Compilation : 24/11/2026 16:38:34

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    Long id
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
    Set<String> champsEnvoyes
============== FIN DU RAPPORT ===================
*/
