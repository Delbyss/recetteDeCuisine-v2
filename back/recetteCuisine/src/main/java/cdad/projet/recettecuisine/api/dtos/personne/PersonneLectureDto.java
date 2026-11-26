package cdad.projet.recettecuisine.api.dtos.personne;

import cdad.projet.recettecuisine.api.dtos.commons.IdPlausible;
import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** Profil public : ni adresse mail, ni mot de passe, ni hachage. */
@Getter
@Setter
@CopieContraintes(Personne.class)
public class PersonneLectureDto extends DtoBase {
    private String pseudo;

    @IdPlausible
    @CopieContraintes.Include(sourceField = "img", only = {NotNull.class})
    private Long imgId;

    /** Fichier de l'image de profil (clé aléatoire), null sans image : le front l'affiche par /images/fichiers/{clé}, sans connexion. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private String imgFichier;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.Personne
Compilation : 26/11/2026 11:16:12

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    String adresseMail
    String motDePasse
    List<Recette> recettes
    List<Img> images
    List<Avis> avis
    List<Consultation> consultations

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    String imgFichier
============== FIN DU RAPPORT ===================
*/
