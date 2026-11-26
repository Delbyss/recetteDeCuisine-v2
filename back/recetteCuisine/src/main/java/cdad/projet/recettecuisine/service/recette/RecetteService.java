package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.service.commons.Service;

import java.time.LocalDate;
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

    /**
     * Filtres de la liste, cumulables (null ou vide = pas de filtre) : auteur, noms de tags (la recette les a tous),
     * état, mes favoris seulement, texte cherché dans
     * le titre, le pseudo de l'auteur ou la description, catégorie, publication entre dateMin et dateMax (jours inclus).
     */
    record Filtres(Long auteurId, List<String> tags, EtatRecette etat, String recherche, Categorie categorie,
            LocalDate dateMin, LocalDate dateMax, boolean mesFavoris) {}

    /** Les recettes visibles pour moi, filtrées. */
    Page<Recette> rechercher(Filtres filtres, Pageable pageable);
}
