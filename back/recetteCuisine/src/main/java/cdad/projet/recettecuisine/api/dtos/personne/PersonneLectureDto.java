package cdad.projet.recettecuisine.api.dtos.personne;

import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

/** Profil public : ni adresse mail, ni mot de passe, ni hachage. */
@Getter
@Setter
@CopieContraintes(Personne.class)
public class PersonneLectureDto extends DtoBase {
    private String pseudo;

    @Positive(message = "L'identifiant de l'image doit être positif.")
    @CopieContraintes.Include(sourceField = "img", only = {NotNull.class})
    private Long imgId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private boolean archive;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.Personne
Compilation : 02/11/2026 17:12:45

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    String adresseMail
    String motDePasse
    List<Recette> recettes
    List<Img> images
    List<Avis> avis
    List<Consultation> consultations

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
