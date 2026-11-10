package cdad.projet.recettecuisine.api.config.documentation;

import io.swagger.v3.oas.annotations.media.Schema;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Définit par défaut si les propriétés d'une classe doivent être présentes
 * dans les données envoyées, selon la documentation OpenAPI.
 * {@code REQUIRED} les indique comme obligatoires, {@code NOT_REQUIRED} comme
 * facultatives et {@code AUTO} conserve la détermination automatique.
 * Un {@code @Schema(requiredMode = REQUIRED)} ou
 * {@code @Schema(requiredMode = NOT_REQUIRED)} sur une propriété reste prioritaire.
 * Cette annotation agit uniquement sur la documentation : elle ne modifie
 * ni les contraintes de validation ni l'acceptation de la valeur {@code null}.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Inherited
public @interface GlobalSchema {
    Schema.RequiredMode requiredMode() default Schema.RequiredMode.AUTO;
}
