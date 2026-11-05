package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.entities.associations.Commentaire;
import cdad.projet.recettecuisine.persistance.repositories.associations.CommentaireRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import cdad.projet.recettecuisine.service.recette.RecetteService;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Commentaires : visibles si leur recette est publique ou à moi ; seul leur auteur les supprime.
 * Jamais modifiés : la seule écriture après la création est la suppression (texte effacé, ligne gardée).
 */
@Service
public class CommentaireServiceImpl extends AbstractService<Commentaire, Long, CommentaireRepository> implements CommentaireService {
    private final RecetteService recettes;

    public CommentaireServiceImpl(CommentaireRepository repository, CurrentPersonne currentPersonne, RecetteService recettes) {
        super(repository, currentPersonne);
        this.recettes = recettes;
    }

    @Override
    protected Optional<Commentaire> findVisible(Long id, Long moi) { return repository.findVisible(id, moi); }

    @Override
    protected Page<Commentaire> findAllVisible(Long moi, Pageable pageable) { return repository.findAllVisible(moi, pageable); }

    @Override
    protected Long proprietaire(Commentaire commentaire) { return commentaire.getAuteur().getId(); }

    @Override
    @Transactional(readOnly = true)
    public Page<Commentaire> findByRecette(Long recetteId, Pageable pageable) {
        recettes.getById(recetteId); // recette visible pour moi, sinon 404
        return repository.findByRecetteId(recetteId, pageable);
    }

    @Override
    @Transactional
    public Commentaire publier(Long recetteId, Commentaire commentaire) {
        commentaire.setRecette(recettes.getById(recetteId));
        commentaire.setAuteur(currentPersonne.reference());
        return create(commentaire);
    }

    @Override
    @Transactional
    public void supprimer(Long recetteId, Long id) {
        if (!getById(id).getRecette().getId().equals(recetteId)) {
            throw new NotFoundException("Ce commentaire n'existe pas sur cette recette.");
        }
        deleteById(id);
    }

    /** Supprimer = effacer le texte et marquer la ligne ; jamais de suppression réelle depuis l'API. */
    @Override
    @Transactional
    public void deleteById(Long id) {
        updateWith(id, Commentaire::supprimer);
    }
}
