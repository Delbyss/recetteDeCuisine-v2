package cdad.projet.recettecuisine.api.dtos.personne;

import cdad.projet.recettecuisine.api.dtos.commons.IdPlausible;
import cdad.projet.recettecuisine.api.config.json.TexteBrut;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.NotNull;

/** Inscription uniquement : le mot de passe brut n’est jamais un attribut de lecture ou de mise à jour. */
@Getter
@Setter
@CopieContraintes(Personne.class)
public class PersonneInscriptionDto extends DtoBase {
    private String pseudo;
    private String adresseMail;

    /** Facultatif à l'inscription : sans choix, la personne n'a pas d'image. */
    @IdPlausible
    @CopieContraintes.Include(sourceField = "img", except = {NotNull.class})
    private Long imgId;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @TexteBrut
    @NotBlank(message = "Le mot de passe est obligatoire.")
    @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères.")
    private String motDePasse;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.Personne
Compilation : 05/11/2026 13:40:14

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    List<Recette> recettes
    List<Img> images
    List<Avis> avis
    List<Consultation> consultations

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
