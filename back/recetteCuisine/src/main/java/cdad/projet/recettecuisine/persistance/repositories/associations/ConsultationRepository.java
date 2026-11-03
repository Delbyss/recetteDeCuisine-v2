package cdad.projet.recettecuisine.persistance.repositories.associations;

import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ConsultationRepository extends BaseRepository<Consultation, CompositeId2Long> {
    /** Historique et favoris d'une seule personne : jamais la liste de toutes les consultations. */
    Page<Consultation> findAllByPersonne_Id(Long personneId, Pageable pageable);

    long countByPersonne_Id(Long personneId);
}
