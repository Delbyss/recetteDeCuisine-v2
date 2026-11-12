package cdad.projet.recettecuisine.api.dtos.associations.avis;

import cdad.projet.recettecuisine.api.config.documentation.GlobalSchema;
import cdad.projet.recettecuisine.api.dtos.commons.DtoModification;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * Contrat PATCH : propriétés facultatives dans le schéma, contraintes métier conservées.
 * Retient les champs envoyés (DtoModification) : seuls ceux-là sont validés puis recopiés dans l'entité.
 */
@GlobalSchema(requiredMode = Schema.RequiredMode.NOT_REQUIRED)
@Getter
@Setter
@CopieContraintes(Avis.class)
public class AvisModificationDto extends DtoModification {
    private Integer etoiles;

    private String texte;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.associations.Avis
Compilation : 10/11/2026 17:02:02

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    CompositeId2Long id
    Personne personne
    Recette recette
    Instant dateAvis

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    Set<String> champsEnvoyes
============== FIN DU RAPPORT ===================
*/
