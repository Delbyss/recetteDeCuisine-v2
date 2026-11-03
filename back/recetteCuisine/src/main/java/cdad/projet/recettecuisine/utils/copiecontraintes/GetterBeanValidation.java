package cdad.projet.recettecuisine.utils.copiecontraintes;

import java.beans.Introspector;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.MethodNode;

/**
 * Mini-bibliothèque : reconnaît un getter exactement comme Bean Validation (Hibernate Validator) le fait.
 *
 * <p>Bean Validation offre deux façons de déclarer une contrainte sur une propriété : sur l'<b>attribut</b>
 * ({@code @Size private String titre}) ou sur son <b>getter</b> ({@code @Size public String getTitre()}).
 * Les deux s'additionnent, y compris dans l'héritage : un getter redéfini dans une classe enfant
 * <b>ajoute</b> ses règles à celles du parent, sans pouvoir en retirer ni en affaiblir.
 * Le copieur prend en compte cette deuxième façon, côté entité comme côté DTO.
 *
 * <p>Il n'existe pas de « rôle getter » dans le langage Java : c'est une convention de nommage.
 * Les règles ci-dessous reproduisent {@code DefaultGetterPropertySelectionStrategy} et le filtre de
 * {@code AnnotationMetaDataProvider} de Hibernate Validator 9.1 (lus dans le jar du projet), afin que le
 * copieur reconnaisse les mêmes getters que la validation, ni plus ni moins :
 * <ul>
 *   <li>méthode d'instance, non synthétique (donc ni {@code static} ni pont généré par javac), sans paramètre,
 *       quelle que soit sa visibilité ;</li>
 *   <li>{@code getXxx()} renvoyant autre chose que {@code void} ;</li>
 *   <li>{@code isXxx()} ou {@code hasXxx()} renvoyant un {@code boolean} primitif ({@code Boolean} ne compte pas).</li>
 * </ul>
 * Le nom de la propriété suit la décapitalisation JavaBeans : {@code getTitre} donne {@code titre},
 * {@code getURL} reste {@code URL}.
 */
final class GetterBeanValidation {
    private static final String[] PREFIXES = {"get", "is", "has"};

    private GetterBeanValidation() {}

    /** {@code true} si Bean Validation traite cette méthode comme le getter d'une propriété. */
    static boolean estGetter(MethodNode methode) {
        return nomPropriete(methode) != null;
    }

    /** Nom de la propriété lue par ce getter ({@code getTitre} donne {@code titre}), ou {@code null} si ce n'en est pas un. */
    static String nomPropriete(MethodNode methode) {
        if ((methode.access & (Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC)) != 0 || !methode.desc.startsWith("()")) return null;
        Type retour = Type.getReturnType(methode.desc);
        for (String prefixe : PREFIXES) {
            if (!methode.name.startsWith(prefixe) || methode.name.length() == prefixe.length()) continue;
            boolean typeAccepte = prefixe.equals("get") ? retour.getSort() != Type.VOID : retour.getSort() == Type.BOOLEAN;
            if (typeAccepte) return Introspector.decapitalize(methode.name.substring(prefixe.length()));
        }
        return null;
    }

    /** Signature du type renvoyé, génériques compris ({@code ()Ljava/util/List<TT;>;} donne {@code Ljava/util/List<TT;>;}). */
    static String signatureRetour(MethodNode methode) {
        if (methode.signature == null) return Type.getReturnType(methode.desc).getDescriptor();
        return methode.signature.substring(methode.signature.indexOf(')') + 1);
    }

    /**
     * Nom du getter à écrire pour une propriété, pour les messages d'erreur : {@code isArchive} pour un
     * {@code boolean} primitif, {@code getId} sinon.
     */
    static String nomGetterConseille(String propriete, String descripteur) {
        String suffixe = Character.toUpperCase(propriete.charAt(0)) + propriete.substring(1);
        return (descripteur.equals("Z") ? "is" : "get") + suffixe;
    }
}
