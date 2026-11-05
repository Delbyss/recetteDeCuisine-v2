package cdad.projet.recettecuisine.persistance.repositories.associations;

import cdad.projet.recettecuisine.persistance.entities.associations.Commentaire;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CommentaireRepository extends BaseRepository<Commentaire, Long> {
    /** Visible si sa recette est publique ou à moi. */
    @Query("select c from Commentaire c join c.recette r where c.id = :id and " + RecetteRepository.VISIBLE)
    Optional<Commentaire> findVisible(@Param("id") Long id, @Param("moi") Long moi);

    @Query("select c from Commentaire c join c.recette r where " + RecetteRepository.VISIBLE)
    Page<Commentaire> findAllVisible(@Param("moi") Long moi, Pageable pageable);

    /** Les commentaires d'une recette ; sa visibilité est vérifiée avant par le service. */
    Page<Commentaire> findByRecetteId(Long recetteId, Pageable pageable);
}
