package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.persistance.repositories.associations.AvisRepository;
import cdad.projet.recettecuisine.service.ResourcePermissions;
import cdad.projet.recettecuisine.service.commons.AbstractRecipeContentService;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;

import org.springframework.stereotype.Service;

@Service
public class AvisServiceImpl extends AbstractRecipeContentService<Avis, CompositeId2Long, AvisRepository> implements AvisService {
    public AvisServiceImpl(AvisRepository repository, ResourcePermissions permissions) {
        super(repository, permissions);
    }

    /** Un avis par personne et par recette : un second POST répond 409 au lieu d'écraser le premier. */
    @Override
    protected void prepareCreate(Avis entity) {
        if (repository.existsById(entity.getId())) throw KnownConflict.REVIEW.exception();
    }
}
