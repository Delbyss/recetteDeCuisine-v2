package cdad.projet.recettecuisine.api.jackson;

import java.text.Normalizer;
import java.util.regex.Pattern;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.BeanProperty;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.deser.jdk.StringDeserializer;

/**
 * Lecture de tout texte JSON reçu (corps POST, PUT et PATCH, éléments des listes compris) : le texte est nettoyé
 * sans erreur avant la validation, sauf champ @TexteBrut. Les paramètres d'URL (?tag=…) ne passent pas par ici.
 * Ce qui est refusé (retour à la ligne dans un titre…) est décidé ensuite, champ par champ (persistance.commons.Contraintes).
 */
public final class TexteNettoye extends StringDeserializer {
    /** Toutes les façons d'écrire un retour à la ligne (Windows, ancien Mac, séparateurs Unicode). */
    private static final Pattern RETOURS = Pattern.compile("\\r\\n?|[\\u0085\\u2028\\u2029]");
    /** Caractères invisibles : contrôles (sauf retour à la ligne), espace sans largeur, inversions du sens d'écriture. */
    private static final Pattern INVISIBLES = Pattern.compile("[\\p{Cc}&&[^\\n]]|[\\u200B\\uFEFF\\u202A-\\u202E\\u2066-\\u2069]");
    /** Espaces en fin de ligne : une ligne « vide » qui contient des espaces devient vraiment vide. */
    private static final Pattern ESPACES_FIN_DE_LIGNE = Pattern.compile("\\h+\\n");
    /** Trois retours ou plus : au plus une ligne vide entre deux paragraphes. */
    private static final Pattern LIGNES_VIDES = Pattern.compile("\\n{3,}");

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) {
        String texte = super.deserialize(parser, context);
        return texte == null ? null : nettoyer(texte);
    }

    @Override
    public ValueDeserializer<?> createContextual(DeserializationContext context, BeanProperty property) {
        return property != null && property.getAnnotation(TexteBrut.class) != null ? StringDeserializer.instance : this;
    }

    /** «   Léo   » → « Léo » ; un texte vide ou fait seulement d'espaces devient null (absent), comme StringTrimmerEditor de Spring. */
    static String nettoyer(String texte) {
        String propre = Normalizer.normalize(texte, Normalizer.Form.NFC); // un « é » s'écrit d'une seule façon
        propre = RETOURS.matcher(propre).replaceAll("\n");
        propre = propre.replace('\t', ' ');
        propre = INVISIBLES.matcher(propre).replaceAll("");
        propre = ESPACES_FIN_DE_LIGNE.matcher(propre).replaceAll("\n");
        propre = LIGNES_VIDES.matcher(propre).replaceAll("\n\n");
        propre = propre.strip();
        return propre.isEmpty() ? null : propre;
    }
}
