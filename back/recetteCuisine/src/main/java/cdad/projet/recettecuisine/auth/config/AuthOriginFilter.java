package cdad.projet.recettecuisine.auth.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/** Protection CSRF des routes qui émettent/utilisent le cookie refresh : origine exacte et JSON.
 * Origine acceptée : le back lui-même, ou un front de app.auth.allowed-origins (appel relayé par son proxy).
 * Pas de CORS cross-origin autorisé actuellement. Les clients non navigateur sans Origin restent possibles.
 */
public class AuthOriginFilter extends OncePerRequestFilter {
    private final List<String> allowedOrigins;

    public AuthOriginFilter(List<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    public static final RequestMatcher CREDENTIAL_ROUTES = new OrRequestMatcher(
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/v1/auth/login/"),
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/v1/auth/refresh/"),
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/v1/auth/logout/"));

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !CREDENTIAL_ROUTES.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!validRequest(request)) {
            SecurityErrorHandlers.forbidden().handle(request, response, new AccessDeniedException("Origine ou type de contenu interdit."));
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean validRequest(HttpServletRequest request) {
        try {
            if (request.getContentType() == null
                    || !MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(request.getContentType()))) return false;
            String site = request.getHeader("Sec-Fetch-Site");
            if (site != null && !site.equals("same-origin") && !site.equals("none")) return false;
            String rawOrigin = request.getHeader("Origin");
            if (rawOrigin == null) return true; // curl/Postman ne sont pas soumis aux attaques CSRF du navigateur.
            if (allowedOrigins.contains(rawOrigin)) return true; // front connu, relayé par son proxy (même origine pour le navigateur).
            URI origin = URI.create(rawOrigin);
            return request.getScheme().equalsIgnoreCase(origin.getScheme())
                    && request.getServerName().equalsIgnoreCase(origin.getHost())
                    && request.getServerPort() == port(origin)
                    && (origin.getRawPath() == null || origin.getRawPath().isEmpty())
                    && origin.getRawUserInfo() == null && origin.getRawQuery() == null && origin.getRawFragment() == null;
        } catch (IllegalArgumentException error) {
            return false;
        }
    }

    private static int port(URI origin) {
        return origin.getPort() >= 0 ? origin.getPort() : "https".equalsIgnoreCase(origin.getScheme()) ? 443 : 80;
    }
}
