package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.persistance.repositories.recette.TagRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;

import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tags partagés : visibles via une recette publique ou à moi ; jamais renommés ni supprimés par l'API. */
@Service
public class TagServiceImpl extends AbstractService<Tag, Long, TagRepository> implements TagService {
    public TagServiceImpl(TagRepository repository, CurrentPersonne currentPersonne) {
        super(repository, currentPersonne);
    }

    @Override
    protected Optional<Tag> findVisible(Long id, Long moi) { return repository.findVisible(id, moi); }

    @Override
    protected Page<Tag> findAllVisible(Long moi, Pageable pageable) { return repository.findAllVisible(moi, pageable); }

    /** Un nom désigne un tag partagé, quelle que soit sa casse : pas de renommage d'un tag déjà utilisé. */
    @Override
    @Transactional
    public Creation findOrCreate(String nom) {
        String normalise = normaliser(nom);
        var candidate = new Tag();
        candidate.setNom(normalise);
        return repository.findByNom(normalise).map(tag -> new Creation(tag, false))
                .orElseGet(() -> new Creation(repository.save(candidate), true));
    }

    @Override
    @Transactional
    public Tag create(Tag entity) { return findOrCreate(entity.getNom()).tag(); }

    /** « AAA », « aaa » et « aAA » deviennent « Aaa » ; un nom vide est laissé à la validation. */
    private static String normaliser(String nom) {
        if (nom == null || nom.isEmpty()) return nom;
        String minuscules = nom.toLowerCase(Locale.FRENCH);
        return minuscules.substring(0, 1).toUpperCase(Locale.FRENCH) + minuscules.substring(1);
    }
}
