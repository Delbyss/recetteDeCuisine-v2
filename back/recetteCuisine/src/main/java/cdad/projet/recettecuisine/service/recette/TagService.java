package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.service.commons.Service;

import java.util.Collection;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Tags partagés, gérés seulement par les recettes : créés quand une recette les utilise, supprimés quand plus
 * aucune recette ne les utilise. L'API ne fait que les lire (GET /tags/).
 */
public interface TagService extends Service<Tag, Long> {
    /**
     * Le tag de ce nom (quelle que soit sa casse), créé s'il n'existe pas.
     * Nom invalide : 400 sur le champ indiqué (ex. « tags[2] »), avec le message de l'entité Tag.
     */
    Tag findOrCreate(String nom, String champ);

    /** Tags visibles dont le nom commence par debutNom (null = tous), pour l'autocomplétion. */
    Page<Tag> rechercher(String debutNom, Pageable pageable);

    /** Supprime de la base ceux de ces tags qui ne servent plus à aucune recette. */
    void supprimerInutilises(Collection<Long> ids);

    /** Forme enregistrée d'un nom : « AAA », « aaa » et « aAA » deviennent « Aaa » (espaces autour retirés). */
    static String normaliser(String nom) {
        if (nom == null) return null;
        String minuscules = nom.strip().toLowerCase(Locale.FRENCH);
        if (minuscules.isEmpty()) return minuscules; // laissé à la validation (@NotNull, @Size(min = 1))
        return minuscules.substring(0, 1).toUpperCase(Locale.FRENCH) + minuscules.substring(1);
    }
}
