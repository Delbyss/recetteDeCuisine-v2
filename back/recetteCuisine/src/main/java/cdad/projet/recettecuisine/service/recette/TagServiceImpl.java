package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.persistance.repositories.recette.TagRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;

import jakarta.validation.Validator;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tags partagés : visibles via une recette publique ou à moi ; jamais renommés par l'API. */
@Service
public class TagServiceImpl extends AbstractService<Tag, Long, TagRepository> implements TagService {
    private final Validator validator;

    public TagServiceImpl(TagRepository repository, CurrentPersonne currentPersonne, Validator validator) {
        super(repository, currentPersonne);
        this.validator = validator;
    }

    @Override
    protected Optional<Tag> findVisible(Long id, Long moi) { return repository.findVisible(id, moi); }

    @Override
    protected Page<Tag> findAllVisible(Long moi, Pageable pageable) { return repository.findAllVisible(null, moi, pageable); }

    /**
     * Le nom est vérifié ici, avant l'enregistrement, avec les contraintes de l'entité Tag (source de vérité) :
     * sinon l'erreur sortirait plus tard sur le champ « nom », sans dire lequel des tags envoyés est en cause.
     */
    @Override
    @Transactional
    public Tag findOrCreate(String nom, String champ) {
        String normalise = TagService.normaliser(nom);
        validator.validateValue(Tag.class, "nom", normalise).stream().findFirst().ifPresent(erreur -> {
            throw BadRequestException.surChamp(champ, erreur.getMessage());
        });
        return repository.findByNom(normalise).orElseGet(() -> {
            var tag = new Tag();
            tag.setNom(normalise);
            return repository.save(tag);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Tag> rechercher(String debutNom, Pageable pageable) {
        String debut = debutNom == null || debutNom.isBlank() ? null : echapperLike(TagService.normaliser(debutNom)) + "%";
        return repository.findAllVisible(debut, currentPersonne.optionalId(), pageable);
    }

    /**
     * Concurrence (deux requêtes au même moment) : si une autre recette lie ce tag pendant qu'on le supprime,
     * PostgreSQL refuse l'une des deux (clé étrangère fk_recette_tags_tag) : 409 « réessayez » (KnownConflict.TAG_LINK),
     * jamais un lien vers un tag disparu.
     */
    @Override
    @Transactional
    public void supprimerInutilises(Collection<Long> ids) {
        if (!ids.isEmpty()) repository.deleteInutilises(ids);
    }

    /** « \ », « % » et « _ » sont spéciaux dans LIKE : précédés de « \ » (escape de la requête), ils valent eux-mêmes. */
    private static String echapperLike(String texte) {
        return texte.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
