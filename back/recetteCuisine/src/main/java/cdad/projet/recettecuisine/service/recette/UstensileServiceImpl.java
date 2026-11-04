package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import cdad.projet.recettecuisine.persistance.repositories.recette.UstensileRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/** Droits de sa recette : visible si elle est publique ou à moi, modifiable seulement par son auteur, figé dès le premier avis. */
@Service
public class UstensileServiceImpl extends AbstractService<Ustensile, Long, UstensileRepository> implements UstensileService {
    private final RecetteService recettes;

    public UstensileServiceImpl(UstensileRepository repository, CurrentPersonne currentPersonne, RecetteService recettes) {
        super(repository, currentPersonne);
        this.recettes = recettes;
    }

    @Override
    protected Optional<Ustensile> findVisible(Long id, Long moi) { return repository.findVisible(id, moi); }

    @Override
    protected Page<Ustensile> findAllVisible(Long moi, Pageable pageable) { return repository.findAllVisible(moi, pageable); }

    @Override
    protected Long proprietaire(Ustensile ustensile) { return ustensile.getRecette().getAuteur().getId(); }

    /** Recette commentée : contenu figé (ancienne et nouvelle recette lors d'un déplacement). */
    @Override
    protected void requireModifiable(Ustensile ustensile) { recettes.requireContenuModifiable(ustensile.getRecette()); }
}
