package cdad.projet.recettecuisine.persistance.repositories.associations;

import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecetteTagRepository extends BaseRepository<RecetteTag, CompositeId2Long> {
    /** Visible si sa recette est publique ou à moi. */
    @Query("select rt from RecetteTag rt join rt.recette r where r.id = :recetteId and rt.tag.id = :tagId"
            + " and " + RecetteRepository.VISIBLE)
    Optional<RecetteTag> findVisible(@Param("recetteId") Long recetteId, @Param("tagId") Long tagId, @Param("moi") Long moi);

    @Query("select rt from RecetteTag rt join rt.recette r where " + RecetteRepository.VISIBLE)
    Page<RecetteTag> findAllVisible(@Param("moi") Long moi, Pageable pageable);
}
