package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.persistance.repositories.associations.RecetteTagRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.recette.RecetteService;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/** Droits de la recette : lien visible si elle est publique ou à moi ; seul son auteur ajoute ou retire un tag, figé dès le premier avis. */
@Service
public class RecetteTagServiceImpl extends AbstractService<RecetteTag, CompositeId2Long, RecetteTagRepository> implements RecetteTagService {
    private final RecetteService recettes;

    public RecetteTagServiceImpl(RecetteTagRepository repository, CurrentPersonne currentPersonne, RecetteService recettes) {
        super(repository, currentPersonne);
        this.recettes = recettes;
    }

    @Override
    protected Optional<RecetteTag> findVisible(CompositeId2Long id, Long moi) {
        return repository.findVisible(id.getCle1(), id.getCle2(), moi);
    }

    @Override
    protected Page<RecetteTag> findAllVisible(Long moi, Pageable pageable) { return repository.findAllVisible(moi, pageable); }

    @Override
    protected Long proprietaire(RecetteTag recetteTag) { return recetteTag.getRecette().getAuteur().getId(); }

    /** Recette commentée : contenu figé (ancienne et nouvelle recette lors d'un déplacement). */
    @Override
    protected void requireModifiable(RecetteTag recetteTag) { recettes.requireContenuModifiable(recetteTag.getRecette()); }

    /** Clé composée : sans ce contrôle, un second POST du même couple écraserait le lien existant. */
    @Override
    protected void prepareCreate(RecetteTag entity) {
        if (repository.existsById(entity.getId())) throw KnownConflict.RECIPE_TAG.exception();
    }
}
