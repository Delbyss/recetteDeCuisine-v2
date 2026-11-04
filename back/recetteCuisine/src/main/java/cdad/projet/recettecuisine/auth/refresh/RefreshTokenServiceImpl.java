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
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Refresh token (7 j par défaut) : seul son hash SHA-256 est en base ; une famille par login, rotation à chaque refresh.
 * Le verrou du compte (lockOwner) protège aussi les rotations concurrentes entre générations d'une famille.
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

    /** Échange l'ancien jeton (reçu en clair) contre un nouveau de la même famille. */
    @Override
    @Transactional(noRollbackFor = RejectedRefreshToken.class) // un refus révoque la famille : ça doit être commité
    public IssuedToken rotate(String rawToken) {
        String hash = checkedHash(rawToken);
        Personne personne = lockOwner(hash).orElseThrow(RejectedRefreshToken::new);
        RefreshToken token = tokens.findByTokenHash(hash).orElseThrow(RejectedRefreshToken::new); // lu après le verrou : à jour
        if (!usable(token, personne)) {
            tokens.revokeAllByFamily(token.getFamily()); // rejeu = vol possible : on coupe tout l'appareil
            throw new RejectedRefreshToken();
        }
        token.setRevoked(true);
        tokens.save(token);
        return issue(personne, token.getFamily());
    }

    /** Déconnexion : toujours silencieuse, même avec un cookie absent, bidon ou déjà révoqué. */
    @Override
    @Transactional
    public void revokeFamily(String rawToken) {
        if (rawToken == null || !rawToken.matches("[A-Za-z0-9_-]{43}")) return;
        String hash = checkedHash(rawToken);
        if (lockOwner(hash).isPresent()) {
            tokens.findByTokenHash(hash).ifPresent(token -> tokens.revokeAllByFamily(token.getFamily()));
        }
    }

    /**
     * Retrouve le propriétaire du jeton et verrouille sa ligne (SELECT ... FOR UPDATE) jusqu'à la fin de la
     * transaction : une seule opération de jeton à la fois par personne, les autres attendent leur tour.
     */
    private Optional<Personne> lockOwner(String hash) {
        return tokens.findPersonneIdByTokenHash(hash).flatMap(personnes::findForTokenUpdate);
    }

    /** Jeton jamais utilisé, pas expiré, compte actif. */
    private boolean usable(RefreshToken token, Personne personne) {
        return !token.isRevoked() && token.getExpiresAt().isAfter(clock.instant()) && !personne.isArchive();
    }

    /**
     * Émet un nouveau jeton pour la personne et la famille spécifiées.
     */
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
