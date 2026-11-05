package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.persistance.entities.recette.Recette;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Favoris de la personne connectée : privés, sur toute recette visible pour elle (la sienne comprise). */
public interface FavoriService {
    /** Cette recette visible (sinon 404) est-elle dans mes favoris ? */
    boolean estFavori(Long recetteId);

    /** Ajoute la recette visible (sinon 404) à mes favoris ; déjà présente : rien ne change. */
    void ajouter(Long recetteId);

    /** Retire la recette de mes favoris ; absente : rien ne change. */
    void retirer(Long recetteId);

    /** Mes recettes favorites encore visibles. */
    Page<Recette> mesFavoris(Pageable pageable);
}
