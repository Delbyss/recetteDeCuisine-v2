package cdad.projet.recettecuisine.persistance.entities.recette;

import cdad.projet.recettecuisine.persistance.commons.Contraintes;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.entities.Personne;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.persistance.entities.associations.Commentaire;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.persistance.entities.associations.Favori;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.persistance.commons.BaseAbstractPersistable;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Formula;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "recettes", indexes = {
                @Index(name = "ix_recettes_auteur", columnList = "auteur_id"),
                @Index(name = "ix_recettes_img", columnList = "img_id")
})
@Getter
@NoArgsConstructor
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Recette extends BaseAbstractPersistable<Long> {
        private static final int TITRE_MIN_LENGTH = 3;
        private static final int TITRE_MAX_LENGTH = 150;

        @NotNull(message = "Le titre est obligatoire.")
        @Size(min = TITRE_MIN_LENGTH, max = TITRE_MAX_LENGTH, message = "Le titre doit contenir entre "
                        + TITRE_MIN_LENGTH + " et " + TITRE_MAX_LENGTH + " caractères.")
        @Pattern(regexp = Contraintes.UNE_LIGNE, message = "Le titre ne doit pas être vide ni contenir de retour à la ligne.")
        @Column(name = "titre", length = TITRE_MAX_LENGTH, nullable = false)
        @ToString.Include

        private String titre;

        private static final int DESCRIPTION_MAX_LENGTH = 5000;

        @Size(max = DESCRIPTION_MAX_LENGTH, message = "La description ne doit pas dépasser " + DESCRIPTION_MAX_LENGTH
                        + " caractères.")
        @Column(name = "description", length = DESCRIPTION_MAX_LENGTH, nullable = true)
        @ToString.Include
        private String description;

        @NotNull(message = "La catégorie est obligatoire.")
        @Enumerated(EnumType.STRING)
        @Column(name = "categorie", nullable = false)
        @ToString.Include
        private Categorie categorie;

        private static final int PREPARATION_MINUTES_MAX = 10080;

        @PositiveOrZero(message = "La durée de préparation doit être positive ou nulle.")
        @Max(value = PREPARATION_MINUTES_MAX, message = "La durée de préparation ne doit pas dépasser "
                        + PREPARATION_MINUTES_MAX + " minutes.")
        @Column(name = "preparation_minutes", nullable = true)
        @ToString.Include
        private Integer preparationMinutes;

        private static final int CUISSON_MINUTES_MAX = 10080;

        @PositiveOrZero(message = "La durée de cuisson doit être positive ou nulle.")
        @Max(value = CUISSON_MINUTES_MAX, message = "La durée de cuisson ne doit pas dépasser " + CUISSON_MINUTES_MAX
                        + " minutes.")
        @Column(name = "cuisson_minutes", nullable = true)
        @ToString.Include
        private Integer cuissonMinutes;

        private static final int REPOS_MINUTES_MAX = 10080;

        @PositiveOrZero(message = "La durée de repos doit être positive ou nulle.")
        @Max(value = REPOS_MINUTES_MAX, message = "La durée de repos ne doit pas dépasser " + REPOS_MINUTES_MAX
                        + " minutes.")
        @Column(name = "repos_minutes", nullable = true)
        @ToString.Include
        private Integer reposMinutes;

        private static final int PORTIONS_MAX = 1000;

        /** Obligatoire, sans valeur par défaut : le front propose une valeur. */
        @NotNull(message = "Le nombre de portions est obligatoire.")
        @Positive(message = "Le nombre de portions doit être supérieur à zéro.")
        @Max(value = PORTIONS_MAX, message = "Le nombre de portions ne doit pas dépasser " + PORTIONS_MAX + ".")
        @Column(name = "portions", nullable = false)
        @ToString.Include
        private Integer portions;

        private static final int CONSEILS_MAX_LENGTH = 3000;

        @Size(max = CONSEILS_MAX_LENGTH, message = "Les conseils ne doivent pas dépasser " + CONSEILS_MAX_LENGTH
                        + " caractères.")
        @Column(name = "conseils", length = CONSEILS_MAX_LENGTH, nullable = true)
        @ToString.Include
        private String conseils;

        @NotNull(message = "L'auteur est obligatoire.")
        @ManyToOne(fetch = FetchType.LAZY, optional = false)
        @JoinColumn(name = "auteur_id", nullable = false, foreignKey = @ForeignKey(name = "fk_recettes_auteur"))
        private Personne auteur;

        /** Null = aucune image. */
        @ManyToOne(fetch = FetchType.LAZY, optional = true)
        @JoinColumn(name = "img_id", nullable = true, foreignKey = @ForeignKey(name = "fk_recettes_img"))
        private Img img;

        /**
         * Première publication, fixée par le service ; null signifie jamais publiée.
         */
        @Column(name = "date_publication", nullable = true)
        @ToString.Include
        private Instant datePublication;

        @NotNull(message = "L'état de la recette est obligatoire.")
        @Enumerated(EnumType.STRING)
        @Column(name = "etat", nullable = false, length = 20)
        @ToString.Include
        private EtatRecette etat;

        /**
         * Vues : nombre de personnes différentes qui ont vraiment regardé la recette (une consultation par
         * personne, voir ConsultationService.enregistrerVue). Calcul SQL à la lecture, jamais à synchroniser.
         */
        @Formula("(select count(*) from consultations c where c.recette_id = id)")
        @Setter(AccessLevel.NONE)
        private long nombreVues;

        /** Nombre d'avis (notes) reçus ; calcul SQL à la lecture, comme nombreVues. */
        @Formula("(select count(*) from avis a where a.recette_id = id)")
        @Setter(AccessLevel.NONE)
        private long nombreAvis;

        /** Moyenne des étoiles, arrondie à une décimale ; null tant qu'il n'y a aucun avis. */
        @Formula("(select round(avg(a.etoiles), 1) from avis a where a.recette_id = id)")
        @Setter(AccessLevel.NONE)
        private Double noteMoyenne;

        /**
         * Popularité : vues + 2 × commentaires (non supprimés) + (note moyenne − 2,8) × nombre d'avis, écrit
         * somme(étoiles − 2,8) (même valeur, moyenne non arrondie) : une recette notée sous 2,8 perd des points.
         * Calcul SQL à la lecture, comme nombreVues ; sert au tri ?sort=popularite,desc.
         */
        @Formula("((select count(*) from consultations c where c.recette_id = id)"
                        + " + 2 * (select count(*) from commentaires co where co.recette_id = id and co.supprime = false)"
                        + " + coalesce((select sum(a.etoiles - 2.8) from avis a where a.recette_id = id), 0))")
        @Setter(AccessLevel.NONE)
        private double popularite;

        private static final int MAX_INGREDIENTS = 50;

        @NotNull(message = "Les ingrédients doivent être un tableau, éventuellement vide.")
        @Size(max = MAX_INGREDIENTS, message = "Pas plus de " + MAX_INGREDIENTS + " ingrédients par recette.")
        @OneToMany(mappedBy = "recette", cascade = CascadeType.ALL, orphanRemoval = true)
        @OrderBy("id ASC")
        private List<@NotNull(message = "Un ingrédient ne peut pas être nul.") Ingredient> ingredients = new ArrayList<>();

        private static final int MAX_ETAPES = 50;

        @NotNull(message = "Les étapes doivent être un tableau, éventuellement vide.")
        @Size(max = MAX_ETAPES, message = "Pas plus de " + MAX_ETAPES + " étapes par recette.")
        @OneToMany(mappedBy = "recette", cascade = CascadeType.ALL, orphanRemoval = true)
        @OrderBy("ordre ASC")
        private List<@NotNull(message = "Une étape ne peut pas être nulle.") Etape> etapes = new ArrayList<>();

        private static final int MAX_USTENSILES = 30;

        @NotNull(message = "Les ustensiles doivent être un tableau, éventuellement vide.")
        @Size(max = MAX_USTENSILES, message = "Pas plus de " + MAX_USTENSILES + " ustensiles par recette.")
        @OneToMany(mappedBy = "recette", cascade = CascadeType.ALL, orphanRemoval = true)
        @OrderBy("id ASC")
        private List<@NotNull(message = "Un ustensile ne peut pas être nul.") Ustensile> ustensiles = new ArrayList<>();

        private static final int MAX_TAGS = 10;

        @NotNull(message = "Les tags doivent être un tableau, éventuellement vide.")
        @Size(max = MAX_TAGS, message = "Pas plus de " + MAX_TAGS + " tags par recette.")
        // Liste de recettes : les tags de toute la page en une requête, pas une par recette (une page = 100 au plus)
        @BatchSize(size = 100)
        @OneToMany(mappedBy = "recette", cascade = CascadeType.REMOVE)
        private List<RecetteTag> tags = new ArrayList<>();

        @OneToMany(mappedBy = "recette", cascade = CascadeType.REMOVE)
        private List<Avis> avis = new ArrayList<>();

        @OneToMany(mappedBy = "recette", cascade = CascadeType.REMOVE)
        private List<Consultation> consultations = new ArrayList<>();

        @OneToMany(mappedBy = "recette", cascade = CascadeType.REMOVE)
        private List<Commentaire> commentaires = new ArrayList<>();

        @OneToMany(mappedBy = "recette", cascade = CascadeType.REMOVE)
        private List<Favori> favoris = new ArrayList<>();
}
