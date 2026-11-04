package cdad.projet.recettecuisine.auth;

import cdad.projet.recettecuisine.auth.access.AccessTokenService;
import cdad.projet.recettecuisine.auth.identite.PersonnePrincipal;
import cdad.projet.recettecuisine.auth.refresh.RefreshTokenService;
import cdad.projet.recettecuisine.auth.refresh.RefreshTokenService.IssuedToken;

import java.nio.charset.StandardCharsets;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

/**
 * Pas de @Transactional ici : chaque méthode de RefreshTokenService a sa propre transaction.
 * Une transaction englobante annulerait la révocation de famille que rotate conserve en cas de rejeu (noRollbackFor).
 */
@Service
public class AuthServiceImpl implements AuthService {
    private static final int MOT_DE_PASSE_MAX_OCTETS = 72; // maximum de BCrypt, même limite qu'à l'inscription

    private final AuthenticationManager authentication;
    private final AccessTokenService accessTokens;
    private final RefreshTokenService refreshTokens;

    public AuthServiceImpl(AuthenticationManager authentication, AccessTokenService accessTokens,
            RefreshTokenService refreshTokens) {
        this.authentication = authentication;
        this.accessTokens = accessTokens;
        this.refreshTokens = refreshTokens;
    }

    @Override
    public Session login(String adresseMail, String motDePasse) {
        if (motDePasse.getBytes(StandardCharsets.UTF_8).length > MOT_DE_PASSE_MAX_OCTETS) {
            throw new BadCredentialsException("Identifiants invalides."); // même réponse qu'un mot de passe faux
        }
        var auth = authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(adresseMail, motDePasse));
        var principal = (PersonnePrincipal) auth.getPrincipal();
        return session(refreshTokens.createToken(principal.getId()));
    }

    @Override
    public Session refresh(String refreshToken) {
        return session(refreshTokens.rotate(refreshToken));
    }

    @Override
    public void logout(String refreshToken) {
        refreshTokens.revokeFamily(refreshToken);
    }

    /** Un nouveau jeton d'accès accompagne chaque refresh token émis. */
    private Session session(IssuedToken refresh) {
        return new Session(accessTokens.generateToken(refresh.personneId()), refresh.rawToken());
    }
}
