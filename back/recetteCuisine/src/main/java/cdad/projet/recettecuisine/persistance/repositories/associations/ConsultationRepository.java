package cdad.projet.recettecuisine.persistance.repositories.associations;

import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConsultationRepository extends BaseRepository<Consultation, CompositeId2Long> {
    /** Seulement les miennes (vues et favoris sont privés), sur une recette encore visible. */
    @Query("select c from Consultation c join c.recette r where c.personne.id = :personneId and r.id = :recetteId"
            + " and c.personne.id = :moi and " + RecetteRepository.VISIBLE)
    Optional<Consultation> findVisible(@Param("personneId") Long personneId, @Param("recetteId") Long recetteId, @Param("moi") Long moi);

    @Query("select c from Consultation c join c.recette r where c.personne.id = :moi and " + RecetteRepository.VISIBLE)
    Page<Consultation> findAllVisible(@Param("moi") Long moi, Pageable pageable);
}
