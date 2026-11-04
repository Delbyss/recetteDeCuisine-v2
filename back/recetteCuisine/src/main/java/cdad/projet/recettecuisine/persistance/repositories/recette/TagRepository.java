package cdad.projet.recettecuisine.persistance.repositories.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TagRepository extends BaseRepository<Tag, Long> {
    Optional<Tag> findByNom(String nom);

    /** Visible si au moins une de ses recettes est publique ou à moi (un tag sans recette n'est visible par personne). */
    @Query("select t from Tag t where t.id = :id and exists (select 1 from RecetteTag rt join rt.recette r"
            + " where rt.tag = t and " + RecetteRepository.VISIBLE + ")")
    Optional<Tag> findVisible(@Param("id") Long id, @Param("moi") Long moi);

    @Query("select t from Tag t where exists (select 1 from RecetteTag rt join rt.recette r"
            + " where rt.tag = t and " + RecetteRepository.VISIBLE + ")")
    Page<Tag> findAllVisible(@Param("moi") Long moi, Pageable pageable);
}
