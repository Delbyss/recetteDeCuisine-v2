package cdad.projet.recettecuisine.auth.jwt;

import cdad.projet.recettecuisine.auth.config.AuthProperties;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/** Structure de last-projet : JWT signé court, indépendant du refresh opaque conservé en base. */
@Component
public class JwtUtils {
    private static final String ISSUER = "recette-cuisine";
    private final AuthProperties properties;
    private final Clock clock;
    private final SecretKey key;
    private final JwtParser parser;

    public JwtUtils(AuthProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(properties.jwtSecret());
        } catch (IllegalArgumentException error) {
            throw new IllegalArgumentException("JWT_SECRET doit être encodé en Base64.");
        }
        if (bytes.length < 32) throw new IllegalArgumentException("JWT_SECRET doit contenir au moins 32 octets aléatoires.");
        key = new SecretKeySpec(bytes, "HmacSHA256");
        parser = Jwts.parser().verifyWith(key).requireIssuer(ISSUER)
                .sig().clear().add(Jwts.SIG.HS256).and()
                .clock(() -> Date.from(clock.instant())).build();
    }

    public record AccessToken(String value, Instant expiresAt) {}

    public AccessToken generateToken(Long personneId) {
        if (personneId == null || personneId <= 0) throw new IllegalArgumentException("Identifiant de compte invalide.");
        Instant now = clock.instant().truncatedTo(ChronoUnit.SECONDS);
        Instant expiration = now.plus(properties.accessTtl()).truncatedTo(ChronoUnit.SECONDS);
        String token = Jwts.builder().issuer(ISSUER).subject(personneId.toString())
                .id(UUID.randomUUID().toString()).issuedAt(Date.from(now)).expiration(Date.from(expiration))
                .signWith(key, Jwts.SIG.HS256).compact();
        return new AccessToken(token, expiration);
    }

    /** Vérifie signature/algorithme/émetteur/expiration avant de lire l'identifiant stable. */
    public Long getPersonneId(String token) {
        var claims = parser.parseSignedClaims(token).getPayload();
        if (claims.getExpiration() == null || claims.getSubject() == null
                || !claims.getSubject().matches("[1-9][0-9]{0,18}")) throw new JwtException("Jeton invalide.");
        try {
            return Long.valueOf(claims.getSubject());
        } catch (NumberFormatException error) {
            throw new JwtException("Identifiant de jeton invalide.");
        }
    }
}
