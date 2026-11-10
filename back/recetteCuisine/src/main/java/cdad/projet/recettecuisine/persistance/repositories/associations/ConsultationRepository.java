package cdad.projet.recettecuisine.persistance.repositories.associations;

import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConsultationRepository extends BaseRepository<Consultation, CompositeId2Long> {
    /** Seulement les miennes (les vues sont privées), sur une recette encore visible. */
    @Query("select c from Consultation c join c.recette r where c.personne.id = :personneId and r.id = :recetteId"
            + " and c.personne.id = :moi and " + RecetteRepository.VISIBLE)
    Optional<Consultation> findVisible(@Param("personneId") Long personneId, @Param("recetteId") Long recetteId, @Param("moi") Long moi);

    @Query("select c from Consultation c join c.recette r where c.personne.id = :moi and " + RecetteRepository.VISIBLE)
    Page<Consultation> findAllVisible(@Param("moi") Long moi, Pageable pageable);

    /**
     * Première vue : crée la ligne ; vue suivante : change seulement la date (et la version, comme toute modification).
     * Une seule requête SQL (PostgreSQL « on conflict ») plutôt que « chercher puis créer » : deux appels simultanés
     * (double clic, React qui lance ses effets deux fois en développement) ne peuvent pas créer deux fois la même ligne,
     * le second met simplement la date à jour. SQL natif car JPQL ne connaît pas « on conflict ».
     * clearAutomatically : la ligne est relue ensuite depuis la base, pas depuis le cache JPA (qui ne voit pas ce SQL).
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "insert into consultations (personne_id, recette_id, date_derniere_vue, version)"
            + " values (:personneId, :recetteId, :date, 0)"
            + " on conflict (personne_id, recette_id)"
            + " do update set date_derniere_vue = excluded.date_derniere_vue, version = consultations.version + 1",
            nativeQuery = true)
    void enregistrerVue(@Param("personneId") Long personneId, @Param("recetteId") Long recetteId, @Param("date") Instant date);
}
