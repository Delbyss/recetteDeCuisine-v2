package cdad.projet.recettecuisine.persistance.repositories.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

import jakarta.persistence.QueryHint;
import java.util.Optional;
import org.hibernate.jpa.HibernateHints;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface EtapeRepository extends BaseRepository<Etape, Long> {
    /** Visible si sa recette est publique ou à moi. */
    @Query("select e from Etape e join e.recette r where e.id = :id and " + RecetteRepository.VISIBLE)
    Optional<Etape> findVisible(@Param("id") Long id, @Param("moi") Long moi);

    @Query("select e from Etape e join e.recette r where " + RecetteRepository.VISIBLE)
    Page<Etape> findAllVisible(@Param("moi") Long moi, Pageable pageable);

    /** Contrôle avant flush d'une entité déjà modifiée ; la contrainte SQL reste la dernière protection. */
    @QueryHints(@QueryHint(name = HibernateHints.HINT_FLUSH_MODE, value = "COMMIT"))
    @Query("select count(e) > 0 from Etape e where e.recette.id = :recetteId and e.ordre = :ordre and (:etapeId is null or e.id <> :etapeId)")
    boolean isOrderTaken(@Param("recetteId") Long recetteId, @Param("ordre") Integer ordre, @Param("etapeId") Long etapeId);
}
