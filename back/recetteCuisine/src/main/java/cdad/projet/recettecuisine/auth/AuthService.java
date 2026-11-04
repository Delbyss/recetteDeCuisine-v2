package cdad.projet.recettecuisine.auth;

import cdad.projet.recettecuisine.auth.access.AccessTokenService.AccessToken;

/**
 * Les trois moments de la connexion. Login et refresh renvoient toujours les deux jetons ensemble :
 * le jeton d'accès (15 min, en-tête Authorization) et le refresh token en clair (7 j, cookie HttpOnly).
 */
public interface AuthService {
    record Session(AccessToken access, String refreshToken) {
        @Override public String toString() { return "Session[access=" + access + ", refreshToken=REDACTED]"; }
    }

    /** Vérifie mail et mot de passe, ouvre une nouvelle famille de refresh. */
    Session login(String adresseMail, String motDePasse);

    /** Échange le refresh token reçu contre une nouvelle paire de jetons. */
    Session refresh(String refreshToken);

    /** Révoque la famille du refresh token ; silencieux si le jeton est absent ou inconnu. */
    void logout(String refreshToken);
}
