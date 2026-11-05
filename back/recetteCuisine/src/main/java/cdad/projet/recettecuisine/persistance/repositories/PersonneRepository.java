package cdad.projet.recettecuisine.persistance.repositories;

import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PersonneRepository extends BaseRepository<Personne, Long> {
    Optional<Personne> findByAdresseMail(String adresseMail);

    boolean existsByAdresseMail(String adresseMail);

    boolean existsByAdresseMailAndIdNot(String adresseMail, Long id);

    /** Pseudo déjà pris, sans tenir compte de la casse (« Bob » et « bob » se confondent à l'écran). */
    boolean existsByPseudoIgnoreCase(String pseudo);

    boolean existsByPseudoIgnoreCaseAndIdNot(String pseudo, Long id);

    /** Verrou du compte : sérialise création, rotation et révocation des refresh d'une même personne. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Personne p where p.id = :id")
    Optional<Personne> findForTokenUpdate(@Param("id") Long id);
}
