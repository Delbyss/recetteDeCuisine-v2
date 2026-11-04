package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.persistance.repositories.recette.IngredientRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/** Droits de sa recette : visible si elle est publique ou à moi, modifiable seulement par son auteur, figé dès le premier avis. */
@Service
public class IngredientServiceImpl extends AbstractService<Ingredient, Long, IngredientRepository> implements IngredientService {
    private final RecetteService recettes;

    public IngredientServiceImpl(IngredientRepository repository, CurrentPersonne currentPersonne, RecetteService recettes) {
        super(repository, currentPersonne);
        this.recettes = recettes;
    }

    @Override
    protected Optional<Ingredient> findVisible(Long id, Long moi) { return repository.findVisible(id, moi); }

    @Override
    protected Page<Ingredient> findAllVisible(Long moi, Pageable pageable) { return repository.findAllVisible(moi, pageable); }

    @Override
    protected Long proprietaire(Ingredient ingredient) { return ingredient.getRecette().getAuteur().getId(); }

    /** Recette commentée : contenu figé (ancienne et nouvelle recette lors d'un déplacement). */
    @Override
    protected void requireModifiable(Ingredient ingredient) { recettes.requireContenuModifiable(ingredient.getRecette()); }
}
