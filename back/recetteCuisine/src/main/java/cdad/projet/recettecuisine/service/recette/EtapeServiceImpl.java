package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.repositories.recette.EtapeRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/** Droits de sa recette : visible si elle est publique ou à moi, modifiable seulement par son auteur, figé dès le premier avis. */
@Service
public class EtapeServiceImpl extends AbstractService<Etape, Long, EtapeRepository> implements EtapeService {
    private final RecetteService recettes;

    public EtapeServiceImpl(EtapeRepository repository, CurrentPersonne currentPersonne, RecetteService recettes) {
        super(repository, currentPersonne);
        this.recettes = recettes;
    }

    @Override
    protected Optional<Etape> findVisible(Long id, Long moi) { return repository.findVisible(id, moi); }

    @Override
    protected Page<Etape> findAllVisible(Long moi, Pageable pageable) { return repository.findAllVisible(moi, pageable); }

    @Override
    protected Long proprietaire(Etape etape) { return etape.getRecette().getAuteur().getId(); }

    /** Recette commentée : contenu figé (ancienne et nouvelle recette lors d'un déplacement). */
    @Override
    protected void requireModifiable(Etape etape) { recettes.requireContenuModifiable(etape.getRecette()); }

    /** Un ordre par recette : message clair avant la contrainte SQL uk_etapes_recette_ordre. */
    @Override
    protected void prepareSave(Etape entity) {
        if (entity.getOrdre() != null && repository.isOrderTaken(entity.getRecette().getId(), entity.getOrdre(), entity.getId())) {
            throw KnownConflict.STEP_ORDER.exception();
        }
    }
}
