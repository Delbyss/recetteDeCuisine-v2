package cdad.projet.recettecuisine.api.config.json;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Texte reçu tel quel, espaces du début et de la fin compris : exception au nettoyage de TexteNettoye.
 * Pour les mots de passe : en retirer des espaces changerait en silence celui que la personne a choisi.
 */
@Target({ElementType.FIELD, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface TexteBrut {
}
