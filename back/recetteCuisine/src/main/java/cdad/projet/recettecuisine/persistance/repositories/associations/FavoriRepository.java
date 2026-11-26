package cdad.projet.recettecuisine.persistance.repositories.associations;

import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Favori;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.Set;

public interface FavoriRepository extends BaseRepository<Favori, CompositeId2Long> {
    /** Parmi ces recettes, celles qui sont dans les favoris de cette personne : une seule requête pour toute une page. */
    @Query("select f.recette.id from Favori f where f.personne.id = :moi and f.recette.id in :recetteIds")
    Set<Long> findRecetteIdsParmi(@Param("moi") Long moi, @Param("recetteIds") Collection<Long> recetteIds);
}
