package cdad.projet.recettecuisine.auth;

import cdad.projet.recettecuisine.auth.config.AuthProperties;

import cdad.projet.recettecuisine.auth.access.AccessTokenServiceImpl;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccessTokenServiceTest {
    private static final String SECRET = Base64.getEncoder().encodeToString(new byte[32]);
    private final MutableAuthClock clock = new MutableAuthClock();

    private AuthProperties properties(String secret) { return new AuthProperties(secret, Duration.ofMinutes(15), Duration.ofDays(7), false); }

    @Test
    void expirationIsAbsoluteAfterFifteenMinutesNotExtendedByUse() {
        var jwt = new AccessTokenServiceImpl(properties(SECRET), clock);
        var issued = jwt.generateToken(7L);
        assertEquals(clock.instant().plusSeconds(900), issued.expiresAt());
        assertEquals(7L, jwt.getPersonneId(issued.value()));
        clock.set(issued.expiresAt().minusSeconds(1));
        assertEquals(7L, jwt.getPersonneId(issued.value()));
        clock.set(issued.expiresAt().plusSeconds(1));
        assertThrows(JwtException.class, () -> jwt.getPersonneId(issued.value()));
    }

    @Test
    void anotherKeyTamperingMissingExpirationWrongIssuerAndInvalidSubjectAreRejected() {
        var jwt = new AccessTokenServiceImpl(properties(SECRET), clock);
        String value = jwt.generateToken(7L).value();
        var other = new AccessTokenServiceImpl(properties(Base64.getEncoder().encodeToString("a different secret with 32 bytes!".getBytes(java.nio.charset.StandardCharsets.UTF_8))), clock);
        assertThrows(JwtException.class, () -> other.getPersonneId(value));
        assertThrows(JwtException.class, () -> jwt.getPersonneId(value.substring(0, value.length() - 8) + "tampered"));
        var key = new SecretKeySpec(new byte[32], "HmacSHA256");
        String noExpiry = Jwts.builder().issuer("recette-cuisine").subject("7").signWith(key, Jwts.SIG.HS256).compact();
        String wrongIssuer = Jwts.builder().issuer("another-api").subject("7")
                .expiration(Date.from(clock.instant().plusSeconds(900))).signWith(key, Jwts.SIG.HS256).compact();
        String invalidId = Jwts.builder().issuer("recette-cuisine").subject("9999999999999999999")
                .expiration(Date.from(clock.instant().plusSeconds(900))).signWith(key, Jwts.SIG.HS256).compact();
        for (String invalid : new String[]{noExpiry, wrongIssuer, invalidId}) {
            assertThrows(JwtException.class, () -> jwt.getPersonneId(invalid));
        }
        assertFalse(new String(Base64.getUrlDecoder().decode(value.split("\\.")[1]), java.nio.charset.StandardCharsets.UTF_8).contains("adresseMail"));
    }

    @Test
    void missingWeakOrInvalidSecretsAndInvalidDurationsFailAtStartup() {
        assertThrows(IllegalArgumentException.class, () -> properties(""));
        assertThrows(IllegalArgumentException.class, () -> new AccessTokenServiceImpl(properties("not-base64!"), clock));
        assertThrows(IllegalArgumentException.class, () -> new AccessTokenServiceImpl(properties("YWJj"), clock));
        assertThrows(IllegalArgumentException.class, () -> new AuthProperties(SECRET, Duration.ZERO, Duration.ofDays(7), false));
        assertThrows(IllegalArgumentException.class, () -> new AuthProperties(SECRET, Duration.ofDays(8), Duration.ofDays(7), false));
    }
}
