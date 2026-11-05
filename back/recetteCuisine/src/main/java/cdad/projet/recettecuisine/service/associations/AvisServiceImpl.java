package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.persistance.repositories.associations.AvisRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.commons.exceptions.ForbiddenException;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import cdad.projet.recettecuisine.service.recette.RecetteService;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Avis (une note de 1 à 5 avec un texte facultatif) : visibles si leur recette est publique ou à moi.
 * Seul l'auteur de l'avis le modifie ou le supprime (pas l'auteur de la recette). Supprimés avec leur recette.
 * Le premier avis fige le contenu de la recette (RecetteServiceImpl) ; le supprimer la rend de nouveau modifiable.
 */
@Service
public class AvisServiceImpl extends AbstractService<Avis, CompositeId2Long, AvisRepository> implements AvisService {
    private final RecetteService recettes;

    public AvisServiceImpl(AvisRepository repository, CurrentPersonne currentPersonne, RecetteService recettes) {
        super(repository, currentPersonne);
        this.recettes = recettes;
    }

    @Override
    protected Optional<Avis> findVisible(CompositeId2Long id, Long moi) {
        return repository.findVisible(id.getCle1(), id.getCle2(), moi);
    }

    @Override
    protected Page<Avis> findAllVisible(Long moi, Pageable pageable) { return repository.findAllVisible(moi, pageable); }

    @Override
    protected Long proprietaire(Avis avis) { return avis.getPersonne().getId(); }

    /** Sur la recette publique d'un autre ; un avis par personne et par recette (second POST : 409, pas d'écrasement). */
    @Override
    protected void prepareCreate(Avis avis) {
        var recette = avis.getRecette();
        if (recette.getAuteur().getId().equals(currentPersonne.id())) {
            throw new ForbiddenException("Vous ne pouvez pas donner d'avis sur votre propre recette.");
        }
        if (recette.getEtat() != EtatRecette.PUBLIC) throw new NotFoundException("La recette demandée est introuvable.");
        if (repository.existsById(avis.getId())) throw KnownConflict.REVIEW.exception();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Avis> findByRecette(Long recetteId, Pageable pageable) {
        recettes.getById(recetteId); // recette visible pour moi, sinon 404
        return repository.findByRecetteId(recetteId, pageable);
    }

    @Override
    @Transactional
    public Avis donner(Long recetteId, Avis avis) {
        avis.setRecette(recettes.getById(recetteId));
        avis.setPersonne(currentPersonne.reference());
        avis.getId().setCle1(currentPersonne.id());
        avis.getId().setCle2(recetteId);
        return create(avis);
    }
}
