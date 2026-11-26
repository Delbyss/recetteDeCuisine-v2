package cdad.projet.recettecuisine.api.dtos.associations.commentaire;

import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.persistance.entities.associations.Commentaire;
import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** Réponse de l'API ; un commentaire supprimé garde sa place mais n'a plus de texte (supprime = true). */
@Getter
@Setter
@CopieContraintes(Commentaire.class)
public class CommentaireLectureDto extends DtoBase {
    @CopieContraintes.Exclude
    private Long recetteId;

    @CopieContraintes.Exclude
    private Long auteurId;

    /** Pseudo et image de l'auteur : affichage de la discussion sans un appel par commentaire. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String auteurPseudo;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long auteurImgId;

    /** Fichier de l'image de l'auteur (clé aléatoire), null sans image : le front l'affiche par /images/fichiers/{clé}, sans connexion. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private String auteurImgFichier;

    private String texte;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private Instant dateCommentaire;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private boolean supprime;
}

/*
================ RAPPORT DE COPIE ================
Source : cdad.projet.recettecuisine.persistance.entities.associations.Commentaire
Compilation : 26/11/2026 11:16:12

--- ATTRIBUTS SOURCE NON PRIS EN COMPTE PAR LA COPIE ---
    Personne auteur
    Recette recette
    boolean texteCoherent

--- NOUVEAUX ATTRIBUTS DTO SANS CORRESPONDANCE SOURCE ---
    Long recetteId
    Long auteurId
    String auteurPseudo
    Long auteurImgId
    String auteurImgFichier
============== FIN DU RAPPORT ===================
*/
