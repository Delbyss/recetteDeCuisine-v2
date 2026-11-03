package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.persistance.repositories.associations.ConsultationRepository;
import cdad.projet.recettecuisine.service.ResourcePermissions;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Historique et favoris privés : chaque personne ne voit et ne modifie que ses propres consultations. */
@Service
public class ConsultationServiceImpl extends AbstractService<Consultation, CompositeId2Long, ConsultationRepository> implements ConsultationService {
    private final CurrentPersonne current;

    public ConsultationServiceImpl(ConsultationRepository repository, ResourcePermissions permissions, CurrentPersonne current) {
        super(repository, permissions);
        this.current = current;
    }

    @Override
    protected void prepareCreate(Consultation entity) {
        if (repository.existsById(entity.getId())) throw KnownConflict.CONSULTATION.exception();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Consultation> findAll(Pageable pageable) {
        return repository.findAllByPersonne_Id(current.id(), pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public long count() { return repository.countByPersonne_Id(current.id()); }

    /** Contrôle la personne du chemin avant la recherche : 403 que la consultation d'autrui existe ou non. */
    private void checkOwner(CompositeId2Long id) {
        if (id != null && id.isComplete()) permissions.requireOwner(id.getCle1());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Consultation> findById(CompositeId2Long id) {
        checkOwner(id);
        return super.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(CompositeId2Long id) {
        checkOwner(id);
        return super.existsById(id);
    }

    @Override
    @Transactional
    public void deleteById(CompositeId2Long id) {
        checkOwner(id);
        super.deleteById(id);
    }
}
