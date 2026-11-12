package cdad.projet.recettecuisine.api.config.documentation;

import io.swagger.v3.core.jackson.ModelResolver;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Point d'entrée de la documentation de l'API (fichier OpenAPI servi sur {@code /v3/api-docs}).
 * Ne change rien au fonctionnement de l'API : seulement ce que la doc décrit.
 * <p>Springdoc génère la doc en lisant les contrôleurs, puis applique les beans ci-dessous :
 * <ol>
 *   <li>{@link DtoModelResolver} : schéma de chaque DTO (champs, types, null, obligatoires) ;</li>
 *   <li>{@link NommageOperations} : nom et groupe de chaque route ;</li>
 *   <li>{@link #retouchesDocumentation()} : retouches du document complet, dans un ordre fixé.</li>
 * </ol>
 * Chaque étape a sa classe dans ce paquet.
 */
@Configuration(proxyBeanMethods = false)
public class DocumentationApiConfiguration {

    /**
     * Décrit les DTO (champs, types et contraintes). Springdoc récupère ce bean grâce à son type.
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
     * Appelé par Springdoc pour chaque route, avec le contrôleur et la méthode Java qui la traitent.
     *
     * @return le traitement appliqué à chaque opération
     */
    @Bean
    OperationCustomizer nommageOperations() {
        return new NommageOperations();
    }

    /**
     * Appelé une fois sur le document complet. Un seul bean pour imposer l'ordre des étapes :
     * {@link StatutsErreurDoc} lit les cadenas posés par {@link SecuriteDoc} pour ajouter 401 et 403.
     *
     * @return le traitement appliqué au document généré
     */
    @Bean
    OpenApiCustomizer retouchesDocumentation() {
        List<OpenApiCustomizer> etapes = List.of(
                new SecuriteDoc(),       // 1. cadenas (JWT ou cookie) sur les routes protégées
                new StatutsSuccesDoc(),  // 2. POST 201, DELETE 204
                new StatutsErreurDoc());       // 3. format ProblemDetail et erreurs possibles (400 à 409)
        return api -> etapes.forEach(etape -> etape.customise(api));
    }
}
