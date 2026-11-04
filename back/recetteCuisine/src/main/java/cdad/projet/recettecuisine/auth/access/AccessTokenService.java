package cdad.projet.recettecuisine.auth.access;

import java.time.Instant;

/**
 * Jeton d'accès (JWT, 15 min par défaut) : envoyé dans Authorization: Bearer à chaque requête.
 * Rien en base : il est valide tant que sa signature est bonne et qu'il n'a pas expiré.
 */
public interface AccessTokenService {
    record AccessToken(String value, Instant expiresAt) {
        @Override public String toString() { return "AccessToken[value=REDACTED, expiresAt=" + expiresAt + "]"; }
    }

    AccessToken generateToken(Long personneId);

    /** Vérifie signature, algorithme, émetteur et expiration, puis renvoie l'id de la personne. */
    Long getPersonneId(String token);
}
