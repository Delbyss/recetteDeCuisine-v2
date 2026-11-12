package cdad.projet.recettecuisine.api.config.documentation;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;

/**
 * Décrit les réponses d'erreur, toutes au format ProblemDetail de {@code GlobalExceptionHandler} :
 * {@code {status, title, detail, instance, errors: [{field, message}]}} ({@code errors} seulement pour les saisies).
 * Springdoc n'en décrit aucune : le handler choisit le statut à l'exécution, invisible pour lui.
 * Le client généré type ainsi ses erreurs au lieu de {@code unknown} ; le front peut placer chaque
 * {@code errors[].message} sous son champ. Une réponse déjà décrite sur une route n'est pas remplacée.
 * <p>À appliquer après {@link SecuriteDoc} : les 401 et 403 dépendent de ses cadenas.
 */
class StatutsErreurDoc implements OpenApiCustomizer {

    @Override
    public void customise(OpenAPI api) {
        var inputError = new ObjectSchema().description("Erreur sur un champ ; field suit le chemin du JSON (ex. tags[0].nom).")
                .addProperty("field", new StringSchema()).addProperty("message", new StringSchema())
                .required(List.of("field", "message"));
        var problem = new ObjectSchema().description("Erreur au format RFC 9457 (application/problem+json).")
                .addProperty("type", new StringSchema())
                .addProperty("title", new StringSchema())
                .addProperty("status", new IntegerSchema())
                .addProperty("detail", new StringSchema().description("Message destiné à l'utilisateur."))
                .addProperty("instance", new StringSchema())
                .addProperty("errors", new ArraySchema().items(new Schema<>().$ref("#/components/schemas/InputError")))
                .required(List.of("status", "title", "detail"));
        api.getComponents().addSchemas("InputError", inputError).addSchemas("ProblemDetail", problem);

        api.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
            boolean protegee = operation.getSecurity() != null && !operation.getSecurity().isEmpty();
            boolean ecriture = method != PathItem.HttpMethod.GET && !path.startsWith("/api/v1/auth/");
            boolean saisie = operation.getRequestBody() != null
                    || (operation.getParameters() != null && !operation.getParameters().isEmpty());

            if (saisie) erreur(operation, "400", "Saisie invalide : détail par champ dans errors");
            // login : un mot de passe faux répond aussi 401, bien que la route soit publique.
            if (protegee || path.equals("/api/v1/auth/login/")) erreur(operation, "401", "Authentification nécessaire ou invalide");
            if (protegee) erreur(operation, "403", "Accès interdit");
            if (path.contains("{")) erreur(operation, "404", "Ressource introuvable");
            if (ecriture) erreur(operation, "409", "Conflit : donnée déjà existante ou modifiée entre-temps");
        }));
    }

    /** Ajoute une réponse ProblemDetail, sauf si la route décrit déjà ce statut. */
    private static void erreur(Operation operation, String statut, String description) {
        if (operation.getResponses().containsKey(statut)) return;
        var media = new MediaType().schema(new Schema<>().$ref("#/components/schemas/ProblemDetail"));
        operation.getResponses().addApiResponse(statut, new ApiResponse().description(description)
                .content(new Content().addMediaType("application/problem+json", media)));
    }
}
