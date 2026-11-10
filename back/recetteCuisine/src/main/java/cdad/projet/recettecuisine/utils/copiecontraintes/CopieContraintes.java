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
 *     private List<IngredientDto> ingredients;                 // source List<@NotNull Ingredient> : @Size, @NotNull,
 *                                                              // élément @NotNull, et @Valid ajouté sur l'élément
 *     private List<@CopieContraintes.Include(source = Tag.class, sourceField = "nom") String> tags;
 * }                                                            // liste : règles de Recette.tags ; chaque String : Tag.nom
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
 *   <li>les contraintes des éléments ({@code List<@NotNull Ingredient>}) sont copiées sur le même élément du DTO ;</li>
 *   <li>DTO copié depuis le type source, seul ou dans une liste ({@code Ingredient} → {@code IngredientDto} annoté
 *       {@code @CopieContraintes(Ingredient.class)}) : les contraintes standard passent et le copieur ajoute
 *       {@code @Valid} ({@code List<@Valid IngredientDto>}), pour que l'intérieur de chaque élément soit validé ;</li>
 *   <li>même conteneur, éléments différents ({@code List<RecetteTag>} → {@code List<String>}) : seules les règles du
 *       conteneur passent ({@code @NotNull}, {@code @Null}, {@code @Size}, {@code @NotEmpty}) ;</li>
 *   <li>autres types différents : {@link Include} explicite requis, et seules {@code @NotNull}/{@code @Null} passent ;</li>
 *   <li>{@link Include} dans les chevrons ({@code List<@Include(…) String>}) : comme en Bean Validation, il vise chaque
 *       élément, qui reçoit les contraintes de {@code sourceField} (obligatoire) ;</li>
 *   <li>seules les contraintes sont copiées : ni {@code @Valid} de la source, ni Jackson, ni JPA ;</li>
 *   <li>{@code Include}/{@code Exclude} se placent sur l'attribut ou sur le getter, sans se contredire ;</li>
 *   <li>{@code Include(source = Tag.class)} prend la règle dans une autre classe que celles de {@code value} ;</li>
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
    /**
     * Classes sources (entités ou records), attributs hérités compris ; un même nom dans deux sources est refusé.
     * Vide : seuls les membres marqués {@link Include} avec {@code source} reçoivent des contraintes.
     */
    Class<?>[] value() default {};

    /** {@code true} : seuls les membres marqués {@link Include} reçoivent des contraintes (toujours le cas sans {@code value}). */
    boolean onlyExplicitlyIncluded() default false;

    /**
     * Active ou affine la copie sur un champ d'instance, sur un getter redéfini d'attribut hérité, ou sur un élément
     * ({@code List<@Include(…) String>}). {@code only} et {@code except} sont exclusifs ; un {@code sourceField}
     * introuvable fait échouer le build.
     */
    @Target({ElementType.FIELD, ElementType.METHOD, ElementType.TYPE_USE})
    @Retention(RetentionPolicy.RUNTIME)
    @interface Include {
        /** Classe où chercher {@code sourceField} ; {@code void.class} (défaut) = les classes de {@link CopieContraintes#value()}. */
        Class<?> source() default void.class;

        /** Nom du champ source ; vide = même nom que la propriété DTO (obligatoire sur un élément). */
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
