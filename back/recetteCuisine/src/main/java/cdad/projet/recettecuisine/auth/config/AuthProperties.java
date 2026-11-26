package cdad.projet.recettecuisine.auth.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Durées partagées entre jetons, cookies et réponses. Aucune clé secrète de secours.
 * allowedOrigins : fronts autorisés à appeler login/refresh/logout depuis un navigateur, en plus du back lui-même. */
@ConfigurationProperties("app.auth")
public record AuthProperties(String jwtSecret, @DefaultValue("15m") Duration accessTtl,
        @DefaultValue("7d") Duration refreshTtl, @DefaultValue("false") boolean secureCookie,
        @DefaultValue List<String> allowedOrigins) {
    public AuthProperties {
        allowedOrigins = List.copyOf(allowedOrigins);
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalArgumentException("JWT_SECRET est obligatoire : clé aléatoire encodée en Base64, au moins 32 octets.");
        }
        if (accessTtl == null || accessTtl.compareTo(Duration.ofSeconds(1)) < 0
                || refreshTtl == null || refreshTtl.compareTo(accessTtl) <= 0) {
            throw new IllegalArgumentException("La durée d'accès doit être d'au moins une seconde, et celle du refresh doit être supérieure.");
        }
    }

    @Override
    public String toString() {
        return "AuthProperties[secret=REDACTED, accessTtl=" + accessTtl + ", refreshTtl=" + refreshTtl + ", secureCookie=" + secureCookie
                + ", allowedOrigins=" + allowedOrigins + "]";
    }
}
