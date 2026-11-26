package cdad.projet.recettecuisine.persistance.repositories.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecetteRepository extends BaseRepository<Recette, Long> {
    /**
     * Visible = publique ou à moi. LA règle, écrite une seule fois : toutes les requêtes qui dépendent
     * d'une recette la réutilisent (alias r pour la recette, paramètre :moi).
     */
    String VISIBLE = "(r.etat = PUBLIC or r.auteur.id = :moi)";

    @Query("select r from Recette r where r.id = :id and " + VISIBLE)
    Optional<Recette> findVisible(@Param("id") Long id, @Param("moi") Long moi);

    /**
     * Les recettes visibles pour moi, avec des filtres facultatifs et cumulables (null = pas de filtre) :
     * - auteurId : les recettes de cet auteur (toutes les miennes, seulement les publiques d'un autre) ;
     * - tags : les recettes qui ont tous ces tags (noms déjà normalisés et sans doublon, « Dessert ») ; nbTags = leur
     *   nombre, 0 = pas de filtre. Une recette devenue privée sort simplement du résultat, le tag reste tant qu'une
     *   recette l'utilise ;
     * - etat : PUBLIC = le catalogue, même connecté ; PRIVE = seulement les miennes (VISIBLE reste appliqué) ;
     * - motif : texte cherché dans le titre, le pseudo de l'auteur ou la description (motif LIKE déjà en
     *   minuscules et entouré de %) ;
     * - categorie : cette catégorie seulement ;
     * - depuis / avant : publiée à partir de depuis (inclus) et avant avant (exclu) ;
     * - mesFavoris : true = seulement les recettes de mes favoris (false = pas de filtre).
     * L'auteur est chargé dans la même requête (son pseudo est dans la liste) : pas une requête par recette.
     */
    @EntityGraph(attributePaths = "auteur")
    @Query("select r from Recette r where " + VISIBLE
            + " and (:auteurId is null or r.auteur.id = :auteurId)"
            + " and (:nbTags = 0 or (select count(rt) from RecetteTag rt where rt.recette = r and rt.tag.nom in :tags) = :nbTags)"
            + " and (:etat is null or r.etat = :etat)"
            + " and (:motif is null or lower(r.titre) like :motif or lower(r.auteur.pseudo) like :motif"
            + " or lower(r.description) like :motif)"
            + " and (:categorie is null or r.categorie = :categorie)"
            + " and (cast(:depuis as Instant) is null or r.datePublication >= :depuis)"
            + " and (cast(:avant as Instant) is null or r.datePublication < :avant)"
            + " and (:mesFavoris = false or exists (select 1 from Favori f where f.recette = r and f.personne.id = :moi))")
    Page<Recette> rechercher(@Param("auteurId") Long auteurId, @Param("tags") Collection<String> tags,
            @Param("nbTags") long nbTags, @Param("etat") EtatRecette etat,
            @Param("motif") String motif, @Param("categorie") Categorie categorie, @Param("depuis") Instant depuis,
            @Param("avant") Instant avant, @Param("mesFavoris") boolean mesFavoris, @Param("moi") Long moi,
            Pageable pageable);

    /** Mes recettes favorites, encore visibles pour moi (une recette d'un autre repassée en privé disparaît). */
    @EntityGraph(attributePaths = "auteur")
    @Query("select r from Recette r where exists (select 1 from Favori f where f.recette = r and f.personne.id = :moi)"
            + " and " + VISIBLE)
    Page<Recette> findFavoris(@Param("moi") Long moi, Pageable pageable);
}
