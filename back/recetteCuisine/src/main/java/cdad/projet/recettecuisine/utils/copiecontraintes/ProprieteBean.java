package cdad.projet.recettecuisine.utils.copiecontraintes;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Propriété au sens de Bean Validation : un nom ({@code titre}) et les membres qui la déclarent,
 * c'est-à-dire l'attribut et/ou un ou plusieurs getters (voir {@link GetterBeanValidation}).
 *
 * <p>Côté source, les membres viennent de toute la hiérarchie de l'entité, et leurs contraintes s'additionnent.
 * Côté DTO, ils viennent du DTO lui-même, ou de ses parents pour une propriété héritée.
 */
final class ProprieteBean {
    /**
     * Membre porteur d'annotations : un attribut <b>ou</b> un getter (l'autre vaut {@code null}).
     *
     * @param proprietaire nom interne de la classe qui déclare le membre ({@code cdad/.../DtoBase})
     */
    record Membre(FieldNode attribut, MethodNode getter, String proprietaire) {
        static Membre de(FieldNode attribut, String proprietaire) { return new Membre(attribut, null, proprietaire); }
        static Membre de(MethodNode getter, String proprietaire) { return new Membre(null, getter, proprietaire); }

        boolean estGetter() { return getter != null; }

        /** Nom affiché et enregistré dans {@link TamponCopieDto#annotations()} : {@code titre} ou {@code getTitre()}. */
        String libelle() { return estGetter() ? getter.name + "()" : attribut.name; }

        /** Annotations RUNTIME, ou {@code null}. */
        List<AnnotationNode> visibles() { return estGetter() ? getter.visibleAnnotations : attribut.visibleAnnotations; }

        /** Annotations CLASS, ou {@code null}. */
        List<AnnotationNode> invisibles() { return estGetter() ? getter.invisibleAnnotations : attribut.invisibleAnnotations; }

        /** Liste RUNTIME ou CLASS du membre, créée si absente, pour y ajouter une annotation. */
        List<AnnotationNode> liste(boolean visible) {
            if (visible) {
                if (visibles() == null) { if (estGetter()) getter.visibleAnnotations = new ArrayList<>(); else attribut.visibleAnnotations = new ArrayList<>(); }
                return visibles();
            }
            if (invisibles() == null) { if (estGetter()) getter.invisibleAnnotations = new ArrayList<>(); else attribut.invisibleAnnotations = new ArrayList<>(); }
            return invisibles();
        }
    }

    final String nom;
    /** Type générique complet, variables de type résolues ; vient de l'attribut s'il existe, sinon du getter. */
    String signature;
    /** Attribut, ou {@code null} pour une propriété calculée (getter seul). */
    Membre attribut;
    /** Getters, de la classe la plus haute à la plus basse dans la hiérarchie. */
    final List<Membre> getters = new ArrayList<>();

    ProprieteBean(String nom) { this.nom = nom; }

    /** Tous les membres qui déclarent la propriété : attribut d'abord, puis getters. */
    List<Membre> membres() {
        var membres = new ArrayList<Membre>();
        if (attribut != null) membres.add(attribut);
        membres.addAll(getters);
        return membres;
    }

    /** Classe qui déclare la propriété : celle de l'attribut, sinon du premier getter. */
    String proprietaire() { return (attribut != null ? attribut : getters.getFirst()).proprietaire(); }
}
