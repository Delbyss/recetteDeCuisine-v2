package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.persistance.repositories.recette.IngredientRepository;
import cdad.projet.recettecuisine.service.ResourcePermissions;
import cdad.projet.recettecuisine.service.commons.AbstractRecipeContentService;

import org.springframework.stereotype.Service;

@Service
public class IngredientServiceImpl extends AbstractRecipeContentService<Ingredient, Long, IngredientRepository> implements IngredientService {
    public IngredientServiceImpl(IngredientRepository repository, ResourcePermissions permissions) {
        super(repository, permissions);
    }
}
