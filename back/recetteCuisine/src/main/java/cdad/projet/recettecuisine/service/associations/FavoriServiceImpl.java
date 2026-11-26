package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Favori;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.repositories.associations.FavoriRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;
import cdad.projet.recettecuisine.service.recette.RecetteService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Collection;
import java.util.Set;

/** Pas d'AbstractService : un favori n'a rien à modifier, seulement ajouter, retirer et lister les miens. */
@Service
public class FavoriServiceImpl implements FavoriService {
    private final FavoriRepository favoris;
    private final RecetteService recettes;
    private final RecetteRepository recettesRepository;
    private final CurrentPersonne currentPersonne;

    public FavoriServiceImpl(FavoriRepository favoris, RecetteService recettes, RecetteRepository recettesRepository,
            CurrentPersonne currentPersonne) {
        this.favoris = favoris;
        this.recettes = recettes;
        this.recettesRepository = recettesRepository;
        this.currentPersonne = currentPersonne;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estFavori(Long recetteId) {
        recettes.getById(recetteId); // recette visible pour moi, sinon 404
        return favoris.existsById(cle(recetteId));
    }

    @Override
    @Transactional
    public void ajouter(Long recetteId) {
        Recette recette = recettes.getById(recetteId);
        var id = cle(recetteId);
        if (favoris.existsById(id)) return;
        var favori = new Favori();
        favori.setId(id);
        favori.setPersonne(currentPersonne.reference());
        favori.setRecette(recette);
        favoris.save(favori);
    }

    @Override
    @Transactional
    public void retirer(Long recetteId) {
        favoris.findById(cle(recetteId)).ifPresent(favoris::delete);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> parmiMesFavoris(Collection<Long> recetteIds) {
        var moi = currentPersonne.optionalId();
        if (moi == null || recetteIds.isEmpty()) return Set.of();
        return favoris.findRecetteIdsParmi(moi, recetteIds);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Recette> mesFavoris(Pageable pageable) {
        return recettesRepository.findFavoris(currentPersonne.id(), pageable);
    }

    /** Clé (moi, recette) : on ne touche jamais aux favoris d'un autre. */
    private CompositeId2Long cle(Long recetteId) {
        var id = new CompositeId2Long();
        id.setCle1(currentPersonne.id());
        id.setCle2(recetteId);
        return id;
    }
}
