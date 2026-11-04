package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.persistance.repositories.associations.ConsultationRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.commons.exceptions.ForbiddenException;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consultations visibles si leur recette est publique ou à moi. Seule la personne qui a consulté modifie la sienne
 * (favori). Supprimées avec leur recette (cascade JPA), pas depuis l'API.
 */
@Service
public class ConsultationServiceImpl extends AbstractService<Consultation, CompositeId2Long, ConsultationRepository> implements ConsultationService {
    private final RecetteRepository recettes;

    public ConsultationServiceImpl(ConsultationRepository repository, CurrentPersonne currentPersonne, RecetteRepository recettes) {
        super(repository, currentPersonne);
        this.recettes = recettes;
    }

    @Override
    protected Optional<Consultation> findVisible(CompositeId2Long id, Long moi) {
        return repository.findVisible(id.getCle1(), id.getCle2(), moi);
    }

    @Override
    protected Page<Consultation> findAllVisible(Long moi, Pageable pageable) { return repository.findAllVisible(moi, pageable); }

    @Override
    protected Long proprietaire(Consultation consultation) { return consultation.getPersonne().getId(); }

    /** Sur la recette publique d'un autre ; clé composée : un second POST du même couple répond 409 au lieu d'écraser. */
    @Override
    protected void prepareCreate(Consultation consultation) {
        var recette = consultation.getRecette();
        if (recette.getAuteur().getId().equals(currentPersonne.id())) {
            throw new ForbiddenException("Vous ne pouvez pas consulter votre propre recette.");
        }
        if (recette.getEtat() != EtatRecette.PUBLIC) throw new NotFoundException("La recette demandée est introuvable.");
        if (repository.existsById(consultation.getId())) throw KnownConflict.CONSULTATION.exception();
    }

    @Override
    @Transactional
    public Consultation enregistrerVue(Long recetteId) {
        var id = new CompositeId2Long();
        id.setCle1(currentPersonne.id());
        id.setCle2(recetteId);
        var existante = repository.findById(id);
        if (existante.isPresent()) {
            existante.get().enregistrerVue();
            return existante.get();
        }
        var consultation = new Consultation();
        consultation.setId(id);
        consultation.setPersonne(currentPersonne.reference());
        consultation.setRecette(recettes.findById(recetteId)
                .orElseThrow(() -> new NotFoundException("La recette demandée est introuvable.")));
        consultation.enregistrerVue();
        return create(consultation);
    }
}
