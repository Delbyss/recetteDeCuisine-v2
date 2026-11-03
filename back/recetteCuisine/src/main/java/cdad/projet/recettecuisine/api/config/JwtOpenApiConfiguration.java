package cdad.projet.recettecuisine.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class JwtOpenApiConfiguration {
    @Bean
    OpenApiCustomizer jwtDocumentation() {
        return api -> {
            if (api.getComponents() == null) api.setComponents(new Components());
            api.getComponents().addSecuritySchemes("bearerAuth", new SecurityScheme().type(SecurityScheme.Type.HTTP)
                    .scheme("bearer").bearerFormat("JWT").description("JWT d'accès reçu au login/refresh, durée 15 minutes par défaut."));
            api.getComponents().addSecuritySchemes("refreshCookie", new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                    .in(SecurityScheme.In.COOKIE).name("recette_refresh")
                    .description("Cookie HttpOnly fourni au login, envoyé uniquement aux routes auth ; pas de saisie manuelle dans le navigateur."));
            api.getPaths().forEach((path, item) -> {
                if (!path.startsWith("/api/v1/")) return;
                item.readOperationsMap().forEach((method, operation) -> {
                    boolean write = method != PathItem.HttpMethod.GET && method != PathItem.HttpMethod.HEAD
                            && method != PathItem.HttpMethod.OPTIONS;
                    if (path.equals("/api/v1/auth/refresh/")) {
                        operation.setSecurity(List.of(new SecurityRequirement().addList("refreshCookie")));
                        return;
                    }
                    boolean publicWrite = method == PathItem.HttpMethod.POST
                            && (path.equals("/api/v1/personnes/") || path.equals("/api/v1/auth/login/") || path.equals("/api/v1/auth/logout/"));
                    boolean privateRead = path.startsWith("/api/v1/consultations/") || path.equals("/api/v1/auth/me/");
                    operation.setSecurity((write && !publicWrite) || privateRead
                            ? List.of(new SecurityRequirement().addList("bearerAuth")) : List.of());
                });
            });
        };
    }
}
