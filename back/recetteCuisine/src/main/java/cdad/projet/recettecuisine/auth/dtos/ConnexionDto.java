package cdad.projet.recettecuisine.auth.dtos;

import cdad.projet.recettecuisine.api.config.json.TexteBrut;
import com.fasterxml.jackson.annotation.JsonProperty;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@CopieContraintes(Personne.class)
public class ConnexionDto {
    private String adresseMail;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @TexteBrut
    @NotBlank(message = "Le mot de passe est obligatoire.")
    @Size(min = 1, max = 72, message = "Le mot de passe ne doit pas dépasser 72 caractères.")
    private String motDePasse;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.Personne
Compilation : 05/11/2026 13:40:14

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    Long id
    Long version
    String pseudo
    Img img
    List<Recette> recettes
    List<Img> images
    List<Avis> avis
    List<Consultation> consultations

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    (aucun)
============== FIN DU RAPPORT ===================
*/
