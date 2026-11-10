package cdad.projet.recettecuisine.api.dtos.commons;

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.ElementType.TYPE_USE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Positive;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Identifiant qui <em>pourrait</em> exister : premier blocage, sans interroger la base, d'un id impossible.
 * Un id plausible peut quand même ne pas exister : la recherche répond alors 404.
 * Règle unique pour tous les identifiants : changer ici (ex. ajouter un maximum) change tous les DTO.
 * <p>Contrainte composée : Bean Validation applique les règles posées ci-dessous ({@code @Positive})
 * et renvoie un seul message, celui de {@link #message()}.
 */
@Positive
@Documented
@Constraint(validatedBy = {})
@ReportAsSingleViolation
@Target({FIELD, METHOD, PARAMETER, TYPE_USE, ANNOTATION_TYPE})
@Retention(RUNTIME)
public @interface IdPlausible {
    String message() default "Cet identifiant est invalide.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
