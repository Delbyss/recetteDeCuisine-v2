package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.persistance.entities.associations.Commentaire;
import cdad.projet.recettecuisine.service.commons.Service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CommentaireService extends Service<Commentaire, Long> {
    /** Les commentaires d'une recette visible pour moi (sinon 404), supprimés compris (sans leur texte). */
    Page<Commentaire> findByRecette(Long recetteId, Pageable pageable);

    /** Mon commentaire sur une recette visible pour moi (sinon 404), la mienne comprise. */
    Commentaire publier(Long recetteId, Commentaire commentaire);

    /** Supprime mon commentaire de cette recette (texte effacé, ligne gardée) ; celui d'un autre : 403. */
    void supprimer(Long recetteId, Long id);
}
