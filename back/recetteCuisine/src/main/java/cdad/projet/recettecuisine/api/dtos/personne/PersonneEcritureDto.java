package cdad.projet.recettecuisine.api.dtos.personne;

import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/** POST et PUT : attributs éditables et contraintes copiées depuis l’entité. */
@Getter
@Setter
@CopieContraintes(Personne.class)
public class PersonneEcritureDto extends DtoBase {
    private String pseudo;

    private String adresseMail;

    @CopieContraintes.Include(sourceField = "img", only = {NotNull.class})
    @Positive(message = "L'identifiant de l'image doit être positif.")
    private Long imgId;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.Personne
Compilation : 02/11/2026 17:12:45

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    String motDePasse
    boolean archive
    List<Recette> recettes
    List<Img> images
    List<Avis> avis
    List<Consultation> consultations

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
