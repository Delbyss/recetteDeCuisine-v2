package cdad.projet.recettecuisine.service.commons;

import cdad.projet.recettecuisine.persistance.commons.BasePersistable;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;
import cdad.projet.recettecuisine.service.ResourcePermissions;

import java.io.Serializable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/** Recettes et contenu associé : filtrage SQL commun avant pagination et comptage. */
public abstract class AbstractRecipeContentService<T extends BasePersistable<PK>, PK extends Serializable,
        R extends BaseRepository<T, PK>> extends AbstractService<T, PK, R> {
    protected AbstractRecipeContentService(R repository, ResourcePermissions permissions) {
        super(repository, permissions);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<T> findAll(Pageable pageable) {
        return repository.findAll(permissions.<T>visibleRecipeContent(), pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return repository.count(permissions.<T>visibleRecipeContent());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(PK id) {
        return findById(id).isPresent();
    }
}
