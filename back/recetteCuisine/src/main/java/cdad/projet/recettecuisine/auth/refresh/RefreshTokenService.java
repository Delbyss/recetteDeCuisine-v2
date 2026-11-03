package cdad.projet.recettecuisine.auth.refresh;

import org.springframework.security.authentication.BadCredentialsException;

/** Service technique : pas de CRUD public sur les jetons. */
public interface RefreshTokenService {
    record IssuedToken(String rawToken, Long personneId) {
        @Override public String toString() { return "IssuedToken[rawToken=REDACTED, personneId=" + personneId + "]"; }
    }

    IssuedToken createToken(Long personneId);
    IssuedToken rotate(String rawToken);
    void revokeFamily(String rawToken);

    /** Seul ce rejet attendu conserve les révocations en base malgré la réponse 401. */
    class RejectedRefreshToken extends BadCredentialsException {
        public RejectedRefreshToken() { super("Authentification nécessaire ou invalide."); }
    }
}
