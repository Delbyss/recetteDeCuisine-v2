package cdad.projet.recettecuisine.api.config.documentation;

import io.swagger.v3.oas.models.Operation;
import java.util.List;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.util.ClassUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;

/**
 * Nomme chaque route d'après son contrôleur ({@code RecetteController.getAll}) :
 * <ul>
 *   <li>operationId « contrôleur + méthode » : {@code recetteGetAll}. Hey API en fait le nom de ses fonctions.
 *   Sans cela, Springdoc reprend le nom de la méthode seul ({@code getAll}, présent dans plusieurs contrôleurs)
 *   et numérote les doublons ({@code getAll_2}) selon l'ordre de lecture : un nouveau contrôleur décalerait les numéros ;</li>
 *   <li>tag (groupe dans Swagger UI) « contrôleur » : {@code Recette} au lieu de {@code recette-controller}.</li>
 * </ul>
 */
class NommageOperations implements OperationCustomizer {

    @Override
    public Operation customize(Operation operation, HandlerMethod handlerMethod) {
        // getUserClass : vraie classe, même si Spring l'entoure d'un proxy (sécurité, transactions).
        String controleur = ClassUtils.getUserClass(handlerMethod.getBeanType()).getSimpleName().replaceFirst("Controller$", "");
        String methode = handlerMethod.getMethod().getName();
        operation.setOperationId(StringUtils.uncapitalize(controleur) + StringUtils.capitalize(methode));
        operation.setTags(List.of(controleur));
        return operation;
    }
}
