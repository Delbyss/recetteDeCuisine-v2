package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.persistance.repositories.associations.RecetteTagRepository;
import cdad.projet.recettecuisine.service.ResourcePermissions;
import cdad.projet.recettecuisine.service.commons.AbstractRecipeContentService;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;

import org.springframework.stereotype.Service;

@Service
public class RecetteTagServiceImpl extends AbstractRecipeContentService<RecetteTag, CompositeId2Long, RecetteTagRepository> implements RecetteTagService {
    public RecetteTagServiceImpl(RecetteTagRepository repository, ResourcePermissions permissions) {
        super(repository, permissions);
    }

    /** Clé composée : sans ce contrôle, un second POST du même couple écraserait le lien existant. */
    @Override
    protected void prepareCreate(RecetteTag entity) {
        if (repository.existsById(entity.getId())) throw KnownConflict.RECIPE_TAG.exception();
    }
}
