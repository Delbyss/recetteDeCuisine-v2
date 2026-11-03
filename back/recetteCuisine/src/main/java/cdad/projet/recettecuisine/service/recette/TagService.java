package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.service.commons.Service;

public interface TagService extends Service<Tag, Long> {
    record Creation(Tag tag, boolean created) {}

    Creation findOrCreate(String nom);
}
