package cdad.projet.recettecuisine.api.dtos.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@CopieContraintes(Etape.class)
public class EtapeRecetteDto implements ElementRecetteDto {
    @CopieContraintes.Exclude
    @Positive(message = "L'identifiant de l'étape doit être positif.")
    private Long id;

    private Integer ordre;

    private String texte;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.recette.Etape
Compilation : 02/11/2026 17:12:45

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    Long version
    Recette recette

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
