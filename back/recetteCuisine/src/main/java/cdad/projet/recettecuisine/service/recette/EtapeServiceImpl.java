package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.repositories.recette.EtapeRepository;
import cdad.projet.recettecuisine.service.ResourcePermissions;
import cdad.projet.recettecuisine.service.commons.AbstractRecipeContentService;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;

import org.springframework.stereotype.Service;

@Service
public class EtapeServiceImpl extends AbstractRecipeContentService<Etape, Long, EtapeRepository> implements EtapeService {
    public EtapeServiceImpl(EtapeRepository repository, ResourcePermissions permissions) {
        super(repository, permissions);
    }

    /** Un ordre par recette : message clair avant la contrainte SQL uk_etapes_recette_ordre. */
    @Override
    protected void prepareSave(Etape entity) {
        if (entity.getOrdre() != null && repository.isOrderTaken(entity.getRecette().getId(), entity.getOrdre(), entity.getId())) {
            throw KnownConflict.STEP_ORDER.exception();
        }
    }
}
