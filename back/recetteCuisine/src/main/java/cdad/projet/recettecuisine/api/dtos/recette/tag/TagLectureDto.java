package cdad.projet.recettecuisine.api.dtos.recette.tag;

import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import lombok.Getter;
import lombok.Setter;

/** Réponse de l’API (liste des tags et tags d'une recette). */
@Getter
@Setter
@CopieContraintes(Tag.class)
public class TagLectureDto extends DtoBase {
    private String nom;

    /** Nombre de recettes publiques qui utilisent ce tag (calculé, voir Tag). */
    private long nombreRecettesPubliques;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.recette.Tag
Compilation : 02/11/2026 17:12:45

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    List<RecetteTag> recettes

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
