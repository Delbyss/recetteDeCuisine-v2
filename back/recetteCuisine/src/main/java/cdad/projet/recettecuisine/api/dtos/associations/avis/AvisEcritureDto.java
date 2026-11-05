package cdad.projet.recettecuisine.api.dtos.associations.avis;

import cdad.projet.recettecuisine.api.dtos.commons.DtoVersionnage;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import lombok.Getter;
import lombok.Setter;

/**
 * POST et PUT : la note et son texte facultatif. La recette vient du chemin (/recettes/{id}/avis/)
 * et l'auteur est la personne connectée : aucun des deux n'est dans le corps.
 */
@Getter
@Setter
@CopieContraintes(Avis.class)
public class AvisEcritureDto extends DtoVersionnage {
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
