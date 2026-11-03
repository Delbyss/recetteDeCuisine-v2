package cdad.projet.recettecuisine.persistance.repositories.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

import jakarta.persistence.QueryHint;
import org.hibernate.jpa.HibernateHints;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface EtapeRepository extends BaseRepository<Etape, Long> {
    /** Contrôle avant flush d'une entité déjà modifiée ; la contrainte SQL reste la dernière protection. */
    @QueryHints(@QueryHint(name = HibernateHints.HINT_FLUSH_MODE, value = "COMMIT"))
    @Query("select count(e) > 0 from Etape e where e.recette.id = :recetteId and e.ordre = :ordre and (:etapeId is null or e.id <> :etapeId)")
    boolean isOrderTaken(@Param("recetteId") Long recetteId, @Param("ordre") Integer ordre, @Param("etapeId") Long etapeId);
}
