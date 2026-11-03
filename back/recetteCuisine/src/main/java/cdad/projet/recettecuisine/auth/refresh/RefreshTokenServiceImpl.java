package cdad.projet.recettecuisine.auth.refresh;

import cdad.projet.recettecuisine.auth.config.AuthProperties;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Modèle last-projet : hash SHA-256, famille, rotation et expiration glissante.
 * Le verrou du compte protège aussi les rotations concurrentes entre générations d'une famille.
 */
@Service
public class RefreshTokenServiceImpl implements RefreshTokenService {
    private final RefreshTokenRepository tokens;
    private final PersonneRepository personnes;
    private final AuthProperties properties;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenServiceImpl(RefreshTokenRepository tokens, PersonneRepository personnes,
            AuthProperties properties, Clock clock) {
        this.tokens = tokens;
        this.personnes = personnes;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public IssuedToken createToken(Long personneId) {
        Personne personne = personnes.findForTokenUpdate(personneId).filter(p -> !p.isArchive())
                .orElseThrow(RejectedRefreshToken::new);
        return issue(personne, UUID.randomUUID().toString());
    }

    @Override
    @Transactional(noRollbackFor = RejectedRefreshToken.class)
    public IssuedToken rotate(String rawToken) {
        String hash = checkedHash(rawToken);
        Long id = tokens.findPersonneIdByTokenHash(hash).orElseThrow(RejectedRefreshToken::new);
        Personne personne = personnes.findForTokenUpdate(id).orElseThrow(RejectedRefreshToken::new);
        // Charger le jeton APRÈS le verrou : pas de valeur revoked périmée dans le contexte JPA.
        RefreshToken token = tokens.findByTokenHash(hash).orElseThrow(RejectedRefreshToken::new);
        if (token.isRevoked() || !token.getExpiresAt().isAfter(clock.instant()) || personne.isArchive()) {
            tokens.revokeAllByFamily(token.getFamily());
            throw new RejectedRefreshToken(); // noRollbackFor : la révocation doit réellement être commitée.
        }
        token.setRevoked(true);
        tokens.save(token);
        return issue(personne, token.getFamily());
    }

    @Override
    @Transactional
    public void revokeFamily(String rawToken) {
        if (rawToken == null || !rawToken.matches("[A-Za-z0-9_-]{43}")) return;
        String hash = checkedHash(rawToken);
        tokens.findPersonneIdByTokenHash(hash).ifPresent(id -> {
            if (personnes.findForTokenUpdate(id).isPresent()) {
                tokens.findByTokenHash(hash).ifPresent(token -> tokens.revokeAllByFamily(token.getFamily()));
            }
        });
    }

    private IssuedToken issue(Personne personne, String family) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var token = new RefreshToken();
        token.setTokenHash(checkedHash(raw));
        token.setPersonne(personne);
        token.setFamily(family);
        token.setCreatedAt(clock.instant());
        token.setExpiresAt(token.getCreatedAt().plus(properties.refreshTtl()));
        tokens.save(token);
        return new IssuedToken(raw, personne.getId());
    }

    private static String checkedHash(String raw) {
        if (raw == null || !raw.matches("[A-Za-z0-9_-]{43}")) throw new RejectedRefreshToken();
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 indisponible.", error);
        }
    }
}
