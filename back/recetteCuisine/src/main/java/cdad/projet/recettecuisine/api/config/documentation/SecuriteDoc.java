package cdad.projet.recettecuisine.api.config.documentation;

import cdad.projet.recettecuisine.auth.AuthController;
import cdad.projet.recettecuisine.auth.config.RoutesSecurite;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.pattern.PathPatternParser;

/**
 * Pose le cadenas ({@code security}) sur les routes protégées : Swagger UI y envoie le jeton saisi,
 * Hey API sait quelles fonctions envoient l'en-tête {@code Authorization}.
 * Ne bloque rien : le vrai contrôle d'accès est {@code ApiSecurityConfig}, qui lit les mêmes listes
 * ({@link RoutesSecurite}).
 */
class SecuriteDoc implements OpenApiCustomizer {

    @Override
    public void customise(OpenAPI api) {
        if (api.getComponents() == null) api.setComponents(new Components());
        api.getComponents().addSecuritySchemes("bearerAuth", new SecurityScheme().type(SecurityScheme.Type.HTTP)
                .scheme("bearer").bearerFormat("JWT").description("JWT d'accès reçu au login/refresh, durée 15 minutes par défaut."));
        api.getComponents().addSecuritySchemes("refreshCookie", new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.COOKIE).name(AuthController.REFRESH_COOKIE)
                .description("Cookie HttpOnly fourni au login, envoyé uniquement aux routes auth ; pas de saisie manuelle dans le navigateur."));

        api.getPaths().forEach((path, item) -> {
            if (!path.startsWith("/api/v1/")) return;
            item.readOperationsMap().forEach((method, operation) -> {
                if (path.equals("/api/v1/auth/refresh/")) {
                    operation.setSecurity(List.of(new SecurityRequirement().addList("refreshCookie")));
                    return;
                }
                // Mêmes règles que ApiSecurityConfig, lues dans RoutesSecurite.
                boolean protegee = switch (method) {
                    case GET -> correspond(RoutesSecurite.GET_PROTEGES, path);
                    case POST -> !correspond(RoutesSecurite.POST_PUBLICS, path);
                    default -> true;
                };
                operation.setSecurity(protegee ? List.of(new SecurityRequirement().addList("bearerAuth")) : List.of());
            });
        });
    }

    /** Vrai si le chemin de la doc (ex. /api/v1/recettes/{id}/favori/) correspond à l'un des motifs. */
    private static boolean correspond(List<String> motifs, String path) {
        var chemin = PathContainer.parsePath(path);
        return motifs.stream().anyMatch(motif -> PathPatternParser.defaultInstance.parse(motif).matches(chemin));
    }
}
