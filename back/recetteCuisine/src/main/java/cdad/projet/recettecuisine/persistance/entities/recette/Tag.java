package cdad.projet.recettecuisine.persistance.entities.recette;

import cdad.projet.recettecuisine.persistance.commons.BaseAbstractPersistable;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.Formula;

// Tags lus depuis une liste de recettes : chargés ensemble (même raison que Recette.tags)
@BatchSize(size = 100)
@Entity
@Table(name = "tags", uniqueConstraints = @UniqueConstraint(name = "uk_tags_nom", columnNames = "nom"))
@Getter
@NoArgsConstructor
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Tag extends BaseAbstractPersistable<Long> {
    private static final int NOM_MAX_LENGTH = 50;
    /** Lettres sans accent et accents du français. */
    private static final String NOM_LETTRES = "A-Za-zàâäéèêëîïôöùûüÿçæœÀÂÄÉÈÊËÎÏÔÖÙÛÜŸÇÆŒ";
    /** Comme un hashtag Twitter : lettres, chiffres et _, au moins une lettre (pas que des chiffres). */
    private static final String NOM_PATTERN = "^(?=.*[" + NOM_LETTRES + "])[" + NOM_LETTRES + "0-9_]+$";

    /** Unique sans tenir compte de la casse : le service l'enregistre sous la forme « Aaa » (TagService.normaliser). */
    @NotNull(message = "Le nom du tag est obligatoire.")
    @Size(min = 1, max = NOM_MAX_LENGTH, message = "Le nom du tag ne doit pas dépasser " + NOM_MAX_LENGTH + " caractères.")
    @Pattern(regexp = NOM_PATTERN, message = "Le nom du tag ne contient que des lettres (accents compris), des chiffres et _, "
            + "sans espace ni ponctuation, avec au moins une lettre.")
    @Column(name = "nom", length = NOM_MAX_LENGTH, nullable = false)
    @ToString.Include
    private String nom;

    /**
     * Popularité du tag : nombre de recettes publiques qui l'utilisent (tags les plus utilisés, autocomplétion).
     * Seulement les publiques : le même nombre pour tout le monde, donc un simple calcul SQL à la lecture
     * (index ix_recette_tags_tag). Compter aussi « mes » recettes privées dépendrait de la personne connectée,
     * ce qu'une @Formula ne sait pas faire.
     */
    @Formula("(select count(*) from recette_tags rt join recettes r on r.id = rt.recette_id"
            + " where rt.tag_id = id and r.etat = 'PUBLIC')")
    @Setter(AccessLevel.NONE)
    private long nombreRecettesPubliques;

    @OneToMany(mappedBy = "tag")
    private List<RecetteTag> recettes = new ArrayList<>();

}
