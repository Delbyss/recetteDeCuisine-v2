package cdad.projet.recettecuisine.api.dtos.associations.avis;

import cdad.projet.recettecuisine.api.config.documentation.GlobalSchema;
import cdad.projet.recettecuisine.api.dtos.commons.DtoVersionnage;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/** Contrat PATCH : propriétés facultatives dans le schéma, contraintes métier conservées. */
@GlobalSchema(requiredMode = Schema.RequiredMode.NOT_REQUIRED)
@Getter
@Setter
@CopieContraintes(Avis.class)
public class AvisModificationDto extends DtoVersionnage {
    private Integer etoiles;

    private String texte;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.associations.Avis
Compilation : 05/11/2026 13:40:14

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    CompositeId2Long id
    Personne personne
    Recette recette
    Instant dateAvis

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
