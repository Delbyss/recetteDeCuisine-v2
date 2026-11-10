package cdad.projet.recettecuisine.persistance.entities.recette;

import cdad.projet.recettecuisine.persistance.commons.Contraintes;
import cdad.projet.recettecuisine.persistance.commons.BaseAbstractPersistable;
import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "etapes", uniqueConstraints = @UniqueConstraint(name = "uk_etapes_recette_ordre", columnNames = {"recette_id", "ordre"}))
@Getter
@NoArgsConstructor
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Etape extends BaseAbstractPersistable<Long> {
    public static final int ORDRE_MAX = 1000;

    @NotNull(message = "L'ordre de l'étape est obligatoire.")
    @Positive(message = "L'ordre de l'étape doit être supérieur à zéro.")
    @Max(value = ORDRE_MAX, message = "L'ordre de l'étape ne doit pas dépasser " + ORDRE_MAX + ".")
    @Column(name = "ordre", nullable = false)
    @ToString.Include
    private Integer ordre;

    private static final int TEXTE_MAX_LENGTH = 2000;

    @NotNull(message = "Le texte de l'étape est obligatoire.")
    @Size(min = 1, max = TEXTE_MAX_LENGTH, message = "Le texte de l'étape ne doit pas dépasser " + TEXTE_MAX_LENGTH + " caractères.")
    @Pattern(regexp = Contraintes.PLUSIEURS_LIGNES, message = "Le texte de l'étape ne doit pas être vide.")
    @Column(name = "texte", length = TEXTE_MAX_LENGTH, nullable = false)
    @ToString.Include
    private String texte;

    @NotNull(message = "La recette est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recette_id", nullable = false, foreignKey = @ForeignKey(name = "fk_etapes_recette"))
    private Recette recette;
}
