package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;
import cdad.projet.recettecuisine.service.ResourcePermissions;
import cdad.projet.recettecuisine.service.commons.AbstractRecipeContentService;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;

/**
 * CRUD simple de la recette. L'auteur est imposé par ResourcePermissions.checkCreate.
 * Pas encore repris : gel du contenu publié, archivage au lieu de la suppression, contenu imbriqué (voir rapport).
 */
@Service
public class RecetteServiceImpl extends AbstractRecipeContentService<Recette, Long, RecetteRepository> implements RecetteService {
    private final Clock clock;

    public RecetteServiceImpl(RecetteRepository repository, ResourcePermissions permissions, Clock clock) {
        super(repository, permissions);
        this.clock = clock;
    }

    /** Date de première publication fixée par le serveur, jamais effacée ensuite (les mappers ne la copient pas). */
    @Override
    protected void prepareSave(Recette recette) {
        if (recette.getEtat() == EtatRecette.PUBLIC && recette.getDatePublication() == null) {
            recette.setDatePublication(clock.instant().truncatedTo(ChronoUnit.MICROS));
        }
    }
}
