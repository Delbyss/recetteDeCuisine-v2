package cdad.projet.recettecuisine.persistance.repositories.associations;

import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

public interface ConsultationRepository extends BaseRepository<Consultation, CompositeId2Long> {
}
