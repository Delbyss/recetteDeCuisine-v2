package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.persistance.repositories.recette.TagRepository;
import cdad.projet.recettecuisine.service.ResourcePermissions;
import cdad.projet.recettecuisine.service.commons.AbstractService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TagServiceImpl extends AbstractService<Tag, Long, TagRepository> implements TagService {
    public TagServiceImpl(TagRepository repository, ResourcePermissions permissions) {
        super(repository, permissions);
    }

    /** Un nom exact désigne un tag partagé : pas de renommage d'un tag déjà utilisé. */
    @Override
    @Transactional
    public Creation findOrCreate(String nom) {
        var candidate = new Tag();
        candidate.setNom(nom);
        permissions.checkCreate(candidate);
        return repository.findByNom(nom).map(tag -> new Creation(tag, false))
                .orElseGet(() -> new Creation(repository.save(candidate), true));
    }

    @Override
    @Transactional
    public Tag create(Tag entity) { return findOrCreate(entity.getNom()).tag(); }
}
