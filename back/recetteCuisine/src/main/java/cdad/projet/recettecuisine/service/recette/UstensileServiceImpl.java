package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import cdad.projet.recettecuisine.persistance.repositories.recette.UstensileRepository;
import cdad.projet.recettecuisine.service.ResourcePermissions;
import cdad.projet.recettecuisine.service.commons.AbstractRecipeContentService;

import org.springframework.stereotype.Service;

@Service
public class UstensileServiceImpl extends AbstractRecipeContentService<Ustensile, Long, UstensileRepository> implements UstensileService {
    public UstensileServiceImpl(UstensileRepository repository, ResourcePermissions permissions) {
        super(repository, permissions);
    }
}
