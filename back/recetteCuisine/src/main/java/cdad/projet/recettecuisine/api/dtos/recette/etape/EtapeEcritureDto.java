package cdad.projet.recettecuisine.api.dtos.recette.etape;

import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/** POST et PUT : attributs éditables et contraintes copiées depuis l’entité. */
@Getter
@Setter
@CopieContraintes(Etape.class)
public class EtapeEcritureDto extends DtoBase {
    private Integer ordre;

    private String texte;

    @CopieContraintes.Include(sourceField = "recette", only = {NotNull.class})
    @Positive(message = "L'identifiant de la recette doit être positif.")
    private Long recetteId;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.recette.Etape
Compilation : 02/11/2026 17:12:45

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    (aucun)

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
