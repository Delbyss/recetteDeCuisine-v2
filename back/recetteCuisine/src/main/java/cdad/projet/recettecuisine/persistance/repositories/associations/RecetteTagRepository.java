package cdad.projet.recettecuisine.persistance.repositories.associations;

import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

/** Liens recette-tag : écrits seulement par la recette complète (RecetteServiceImpl), pas de route dédiée. */
public interface RecetteTagRepository extends BaseRepository<RecetteTag, CompositeId2Long> {
}
