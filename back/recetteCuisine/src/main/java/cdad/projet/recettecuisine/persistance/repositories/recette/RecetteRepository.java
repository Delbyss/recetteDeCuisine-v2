package cdad.projet.recettecuisine.persistance.repositories.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    @Query("select r from Recette r where " + VISIBLE)
    Page<Recette> findAllVisible(@Param("moi") Long moi, Pageable pageable);
}
