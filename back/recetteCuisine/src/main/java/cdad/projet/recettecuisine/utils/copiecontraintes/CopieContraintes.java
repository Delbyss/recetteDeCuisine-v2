package cdad.projet.recettecuisine.utils.copiecontraintes;

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Copie dans un DTO les contraintes Jakarta Validation ({@code @NotNull}, {@code @Size}…) des attributs
 * de l'entité source : les règles restent écrites une seule fois, dans l'entité.
 *
 * <pre>{@code
 * @CopieContraintes(Recette.class)
 * public class RecetteEcritureDto extends DtoBase {
 *     private String titre;                                    // reçoit les contraintes de Recette.titre
 *     @Size(max = 100) private String description;             // @Size local remplace celui de l'entité
 *     @CopieContraintes.Include(except = NotNull.class)
 *     private Integer portions;                                // tout sauf @NotNull
 *     @CopieContraintes.Include(sourceField = "auteur", only = NotNull.class)
 *     private Long auteurId;                                   // autre nom et autre type : nullabilité seule
 *     @CopieContraintes.Exclude private Long id;               // rien n'est copié
 * }
 * }</pre>
 *
 * <p>Règles de correspondance, par <b>propriété</b> au sens de Bean Validation (attribut et/ou getter,
 * voir {@link GetterBeanValidation}) :
 * <ul>
 *   <li>une propriété DTO reçoit les contraintes de la propriété source de même nom et même type ;</li>
 *   <li>côté source, les contraintes de l'attribut et des getters de toute la hiérarchie s'additionnent, comme en
 *       Bean Validation (deux {@code @Size} différents sont copiés ensemble dans {@code @Size.List}) ;</li>
 *   <li>côté DTO, elles sont posées sur l'attribut, ou sur le getter si le DTO n'a qu'un getter ;</li>
 *   <li>un attribut absent du DTO est ignoré (il apparaît seulement dans le rapport en bas du DTO) ;</li>
 *   <li>une annotation écrite dans le DTO remplace toute sa famille copiée (règle propre au DTO,
 *       par exemple la force d'un mot de passe en clair, absent de l'entité qui stocke le hash) ;</li>
 *   <li>types différents : {@link Include} explicite requis, et seules {@code @NotNull}/{@code @Null} passent ;</li>
 *   <li>seules les contraintes sont copiées : ni {@code @Valid}, ni Jackson, ni JPA ;</li>
 *   <li>{@code Include}/{@code Exclude} se placent sur l'attribut ou sur le getter, sans se contredire ;</li>
 *   <li>cas particulier, attribut hérité (ex. {@code DtoBase.id}) : le parent partagé n'est jamais modifié ; si la
 *       source lui donne une règle, le build échoue et propose de redéfinir le getter dans l'enfant.</li>
 * </ul>
 *
 * <p>La copie n'apparaît pas dans le source : elle est écrite dans le bytecode par {@link LanceurCopieContraintes}
 * pendant {@code mvn process-classes}. Toute erreur de configuration fait échouer le build.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface CopieContraintes {
    /** Classes sources (entités ou records), attributs hérités compris ; un même nom dans deux sources est refusé. */
    Class<?>[] value();

    /** {@code true} : seuls les membres marqués {@link Include} reçoivent des contraintes. */
    boolean onlyExplicitlyIncluded() default false;

    /**
     * Active ou affine la copie sur un champ d'instance, ou sur un getter redéfini d'attribut hérité.
     * {@code only} et {@code except} sont exclusifs ; un {@code sourceField} introuvable fait échouer le build.
     */
    @Target({ElementType.FIELD, ElementType.METHOD})
    @Retention(RetentionPolicy.RUNTIME)
    @interface Include {
        /** Nom du champ source ; vide = même nom que la propriété DTO. */
        String sourceField() default "";

        /** Ne copie que ces familles de contraintes ; vide = toutes. {@code Size.List.class} vaut {@code Size.class}. */
        Class<? extends Annotation>[] only() default {};

        /** Copie toutes les familles de contraintes sauf celles-ci. */
        Class<? extends Annotation>[] except() default {};
    }

    /** Aucune contrainte copiée sur ce membre ; ses annotations locales restent. */
    @Target({ElementType.FIELD, ElementType.METHOD})
    @Retention(RetentionPolicy.RUNTIME)
    @interface Exclude {}
}
