package cdad.projet.recettecuisine.auth.refresh;

import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;

import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends BaseRepository<RefreshToken, Long> {
    /** Lecture de l'ID seul, avant de verrouiller le compte puis de charger le jeton. */
    @Query("select t.personne.id from RefreshToken t where t.tokenHash = :hash")
    Optional<Long> findPersonneIdByTokenHash(@Param("hash") String hash);

    Optional<RefreshToken> findByTokenHash(String hash);

    @Modifying
    @Query("update RefreshToken t set t.revoked = true where t.family = :family and t.revoked = false")
    void revokeAllByFamily(@Param("family") String family);
}
