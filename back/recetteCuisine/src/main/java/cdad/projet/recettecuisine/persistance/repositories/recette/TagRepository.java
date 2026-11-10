package cdad.projet.recettecuisine.persistance.repositories.recette;

import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TagRepository extends BaseRepository<Tag, Long> {
    /** Tag visible : utilisé par au moins une recette publique ou à moi. Alias t, paramètre :moi. */
    String VISIBLE = "exists (select 1 from RecetteTag rt join rt.recette r where rt.tag = t and "
            + RecetteRepository.VISIBLE + ")";

    Optional<Tag> findByNom(String nom);

    @Query("select t from Tag t where t.id = :id and " + VISIBLE)
    Optional<Tag> findVisible(@Param("id") Long id, @Param("moi") Long moi);

    /**
     * Tags visibles dont le nom commence par :debut (autocomplétion) ; :debut null = tous.
     * :debut arrive déjà normalisé (« Des ») et échappé (« _ » et « % » sont des jokers de LIKE) par le service.
     */
    @Query("select t from Tag t where (:debut is null or t.nom like :debut escape '\\') and " + VISIBLE)
    Page<Tag> findAllVisible(@Param("debut") String debut, @Param("moi") Long moi, Pageable pageable);

    /**
     * Supprime parmi ces tags ceux qu'aucune recette n'utilise plus (un tag n'existe que par ses recettes).
     * flushAutomatically : les liens retirés juste avant doivent être en base pour que « not exists » les voie.
     */
    @Modifying(flushAutomatically = true)
    @Query("delete from Tag t where t.id in :ids and not exists (select 1 from RecetteTag rt where rt.tag = t)")
    void deleteInutilises(@Param("ids") Collection<Long> ids);
}
