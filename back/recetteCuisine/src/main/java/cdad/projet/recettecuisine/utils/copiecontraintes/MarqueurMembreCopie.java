package cdad.projet.recettecuisine.utils.copiecontraintes;

import java.lang.annotation.*;

/**
 * Posé par {@link MoteurCopieContraintes} sur chaque champ ou getter qui a reçu des contraintes copiées.
 * Liste leurs descripteurs pour pouvoir les retirer au passage suivant, sans toucher aux annotations
 * écrites par le développeur. Rétention CLASS : invisible en réflexion, interne au moteur.
 */
@Target({ElementType.FIELD, ElementType.METHOD})
@Retention(RetentionPolicy.CLASS)
@interface MarqueurMembreCopie {
    /** Descripteurs ASM des annotations copiées sur ce membre (ex. {@code Ljakarta/validation/constraints/Size;}). */
    String[] value();
}
