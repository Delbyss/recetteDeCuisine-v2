package cdad.projet.recettecuisine.auth.config;

import cdad.projet.recettecuisine.api.erreurs.ApiProblemResponses;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

/** Les erreurs des filtres ne passent pas toutes par le controller advice. */
public final class SecurityErrorHandlers {
    private static final JacksonJsonHttpMessageConverter JSON = new JacksonJsonHttpMessageConverter();
    private static final Logger LOG = LoggerFactory.getLogger(SecurityErrorHandlers.class);

    private SecurityErrorHandlers() {}

    /** Identifiants absents ou invalides dans les filtres : même message/challenge que dans MVC. */
    public static AuthenticationEntryPoint unauthenticated() {
        return (request, response, error) -> write(request, response, HttpStatus.UNAUTHORIZED,
                ApiProblemResponses.UNAUTHENTICATED);
    }

    /** Refus d'accès ou CSRF : 403 sans challenge ni message technique de l'exception Security. */
    public static AccessDeniedHandler forbidden() {
        return (request, response, error) -> write(request, response, HttpStatus.FORBIDDEN,
                ApiProblemResponses.ACCESS_DENIED);
    }

    /** Une panne SQL/configuration du filtre JWT n'est pas un mauvais mot de passe (401). */
    public static void unexpected(HttpServletRequest request, HttpServletResponse response, RuntimeException error) throws IOException {
        LOG.error("Erreur technique pendant l'authentification de la requête.", error);
        write(request, response, HttpStatus.INTERNAL_SERVER_ERROR, ApiProblemResponses.INTERNAL_ERROR);
    }

    private static void write(HttpServletRequest request, HttpServletResponse response,
            HttpStatus status, String publicMessage) throws IOException {
        var problem = ApiProblemResponses.problem(status, publicMessage);
        // MVC renseigne également instance depuis le chemin, sans recopier les paramètres de requête.
        problem.setInstance(URI.create(request.getRequestURI()));
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        var output = new ServletServerHttpResponse(response);
        output.setStatusCode(status);
        output.getHeaders().putAll(ApiProblemResponses.headers(status, HttpHeaders.EMPTY));
        // Convertisseur Spring/Jackson 3 : le même ProblemDetail que MVC, pas de JSON concaténé à la main.
        JSON.write(problem, MediaType.APPLICATION_PROBLEM_JSON, output);
        output.flush();
    }
}
