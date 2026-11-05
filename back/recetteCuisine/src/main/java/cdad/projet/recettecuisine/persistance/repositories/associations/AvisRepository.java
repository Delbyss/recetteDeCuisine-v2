package cdad.projet.recettecuisine.persistance.repositories.associations;

import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AvisRepository extends BaseRepository<Avis, CompositeId2Long> {
    boolean existsByRecetteId(Long recetteId);

    /** Les avis d'une recette ; sa visibilité est vérifiée avant par le service. */
    Page<Avis> findByRecetteId(Long recetteId, Pageable pageable);

    /** Visible si sa recette est publique ou à moi. */
    @Query("select a from Avis a join a.recette r where a.personne.id = :personneId and r.id = :recetteId"
            + " and " + RecetteRepository.VISIBLE)
    Optional<Avis> findVisible(@Param("personneId") Long personneId, @Param("recetteId") Long recetteId, @Param("moi") Long moi);

    @Query("select a from Avis a join a.recette r where " + RecetteRepository.VISIBLE)
    Page<Avis> findAllVisible(@Param("moi") Long moi, Pageable pageable);
}
