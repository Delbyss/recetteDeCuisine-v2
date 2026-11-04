package cdad.projet.recettecuisine.persistance.repositories.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IngredientRepository extends BaseRepository<Ingredient, Long> {
    /** Visible si sa recette est publique ou à moi. */
    @Query("select i from Ingredient i join i.recette r where i.id = :id and " + RecetteRepository.VISIBLE)
    Optional<Ingredient> findVisible(@Param("id") Long id, @Param("moi") Long moi);

    @Query("select i from Ingredient i join i.recette r where " + RecetteRepository.VISIBLE)
    Page<Ingredient> findAllVisible(@Param("moi") Long moi, Pageable pageable);
}
