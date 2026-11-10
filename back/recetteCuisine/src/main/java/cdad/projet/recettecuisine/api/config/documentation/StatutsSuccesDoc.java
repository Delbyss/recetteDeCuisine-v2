package cdad.projet.recettecuisine.api.config.documentation;

import io.swagger.v3.oas.models.OpenAPI;
import org.springdoc.core.customizers.OpenApiCustomizer;

/**
 * Corrige le statut de réussite des routes CRUD : POST 201 et DELETE 204.
 * Springdoc ne lit que les signatures : il ne voit pas {@code ResponseEntity.status(CREATED)} écrit dans
 * le corps de la méthode ({@code CrudControllerSupport}) et met 200 partout.
 * Les routes {@code /auth/} sont laissées telles quelles (statuts déjà justes).
 */
class StatutsSuccesDoc implements OpenApiCustomizer {

    @Override
    public void customise(OpenAPI api) {
        // item regroupe les opérations HTTP d'une même route.
        api.getPaths().forEach((path, item) -> {
            if (!path.startsWith("/api/v1/") || path.startsWith("/api/v1/auth/")) return;

            // POST : conserve la description du corps de réponse, mais remplace le statut 200 par 201.
            if (item.getPost() != null && item.getPost().getResponses().containsKey("200")) {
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
