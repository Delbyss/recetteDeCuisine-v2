package cdad.projet.recettecuisine.persistance.repositories.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UstensileRepository extends BaseRepository<Ustensile, Long> {
    /** Visible si sa recette est publique ou à moi. */
    @Query("select u from Ustensile u join u.recette r where u.id = :id and " + RecetteRepository.VISIBLE)
    Optional<Ustensile> findVisible(@Param("id") Long id, @Param("moi") Long moi);

    @Query("select u from Ustensile u join u.recette r where " + RecetteRepository.VISIBLE)
    Page<Ustensile> findAllVisible(@Param("moi") Long moi, Pageable pageable);
}
