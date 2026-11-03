package cdad.projet.recettecuisine.persistance.repositories.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

import java.util.Optional;

public interface TagRepository extends BaseRepository<Tag, Long> {
    Optional<Tag> findByNom(String nom);
}
