package cdad.projet.recettecuisine.api.dtos.personne;

import cdad.projet.recettecuisine.api.dtos.commons.IdPlausible;
import cdad.projet.recettecuisine.api.dtos.commons.DtoModification;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import cdad.projet.recettecuisine.api.config.documentation.GlobalSchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * Contrat PATCH : propriétés facultatives dans le schéma, contraintes métier conservées.
 * Retient les champs envoyés (DtoModification) : seuls ceux-là sont validés puis recopiés dans l'entité.
 */
@GlobalSchema(requiredMode = Schema.RequiredMode.NOT_REQUIRED)
@Getter
@Setter
@CopieContraintes(Personne.class)
public class PersonneModificationDto extends DtoModification {
    private String pseudo;

    private String adresseMail;

    @IdPlausible
    @CopieContraintes.Include(sourceField = "img", only = {NotNull.class})
    private Long imgId;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.Personne
Compilation : 10/11/2026 17:02:02

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    Long id
    String motDePasse
    List<Recette> recettes
    List<Img> images
    List<Avis> avis
    List<Consultation> consultations

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    Set<String> champsEnvoyes
============== FIN DU RAPPORT ===================
*/
