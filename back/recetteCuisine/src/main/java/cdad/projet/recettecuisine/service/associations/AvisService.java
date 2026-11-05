package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.service.commons.Service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AvisService extends Service<Avis, CompositeId2Long> {
    /** Les avis d'une recette visible pour moi (sinon 404). */
    Page<Avis> findByRecette(Long recetteId, Pageable pageable);

    /**
     * Mon avis sur cette recette : l'auteur est la personne connectée, la recette vient du chemin.
     * Recette publique d'un autre (sa propre recette : 403, invisible ou privée : 404), un seul avis (409).
     */
    Avis donner(Long recetteId, Avis avis);
}
