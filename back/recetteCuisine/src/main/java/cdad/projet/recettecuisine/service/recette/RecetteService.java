package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import cdad.projet.recettecuisine.service.commons.Service;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.function.Consumer;
import java.util.function.Supplier;

public interface RecetteService extends Service<Recette, Long> {
    /**
     * Contenu envoyé avec la recette : une liste null reste inchangée (PATCH), sinon elle remplace toute l'ancienne.
     * Tags par leur nom : créés s'ils n'existent pas, supprimés de la base quand plus aucune recette ne les utilise.
     */
    record Contenu(List<Ingredient> ingredients, List<Etape> etapes, List<Ustensile> ustensiles, List<String> tags) {
        boolean vide() { return ingredients == null && etapes == null && ustensiles == null && tags == null; }
    }

    /** Recette complète (POST) : la recette et ses listes, créées dans la même transaction. */
    Recette createWith(Supplier<Recette> assembler, Contenu contenu);

    /** Recette complète (PUT, PATCH) : champs modifiés, puis listes envoyées remplacées. */
    Recette updateWith(Long id, Consumer<Recette> changes, Contenu contenu);

    /** 409 si la recette a déjà reçu un avis : son contenu (étapes, ingrédients, ustensiles, tags) est figé. */
    void requireContenuModifiable(Recette recette);

    /** Les recettes visibles pour moi, filtrées par auteur et/ou par nom de tag (null = pas de filtre). */
    Page<Recette> rechercher(Long auteurId, String tag, Pageable pageable);
}
