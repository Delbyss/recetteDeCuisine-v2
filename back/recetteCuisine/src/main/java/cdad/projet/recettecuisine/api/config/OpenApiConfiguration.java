package cdad.projet.recettecuisine.api.config;

import cdad.projet.recettecuisine.api.config.openapi.DtoModelResolver;

import io.swagger.v3.core.jackson.ModelResolver;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Ajuste la documentation générée automatiquement, sans modifier le comportement de l'API. */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

    /**
     * Décrit les DTO (champs, types et contraintes) dans le document OpenAPI.
     * Springdoc récupère ce bean automatiquement grâce à {@code @Bean}.
     *
     * @param provider fournit les outils JSON et la version OpenAPI utilisés par Springdoc
     * @return le convertisseur chargé de produire les schémas des DTO
     */
    @Bean
    ModelResolver dtoModelResolver(ObjectMapperProvider provider) {
        // Utilise le format choisi par springdoc.api-docs.version :
        // OPENAPI_3_1 (valeur par défaut) ajoute "null" aux types autorisés ;
        // OPENAPI_3_0 utilise nullable: true.
        return new DtoModelResolver(provider.jsonMapper(), provider.isOpenapi31());
    }

    /**
     * Retouche le document OpenAPI après sa génération automatique par Springdoc.
     * Pour les routes CRUD, décrit POST avec 201 et DELETE avec 204.
     * Les schémas lecture/écriture/modification proviennent directement des types des contrôleurs.
     *
     * @return le traitement que Springdoc appliquera au document généré
     */
    @Bean
    OpenApiCustomizer crudApiDocumentation() {
        // api est le document généré ; item regroupe les opérations HTTP d'une même route.
        return api -> api.getPaths().forEach((path, item) -> {
            if (!path.startsWith("/api/v1/") || path.startsWith("/api/v1/auth/")) return;

            // POST : conserve la description du corps de réponse, mais remplace le statut 200 par 201.
            if (item.getPost() != null && item.getPost().getResponses().containsKey("200")) {
                if (path.equals("/api/v1/tags/")) {
                    var responses = item.getPost().getResponses();
                    responses.get("200").setDescription("Tag existant réutilisé");
                    responses.addApiResponse("201", new io.swagger.v3.oas.models.responses.ApiResponse()
                            .description("Tag créé").content(responses.get("200").getContent()));
                    return;
                }
                var response = item.getPost().getResponses().remove("200");
                response.setDescription("Created");
                item.getPost().getResponses().addApiResponse("201", response);
            }

            // DELETE : remplace 200 par 204 et retire le corps, puisqu'une réponse 204 est vide.
            if (item.getDelete() != null && item.getDelete().getResponses().containsKey("200")) {
                var response = item.getDelete().getResponses().remove("200");
                response.setDescription("No Content");
                response.setContent(null);
                item.getDelete().getResponses().addApiResponse("204", response);
            }
        });
    }
}
