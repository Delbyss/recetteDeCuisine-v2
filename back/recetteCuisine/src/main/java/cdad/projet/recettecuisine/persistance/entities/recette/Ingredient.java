package cdad.projet.recettecuisine.persistance.entities.recette;

import cdad.projet.recettecuisine.persistance.commons.Contraintes;
import cdad.projet.recettecuisine.persistance.commons.BaseAbstractPersistable;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "ingredients", indexes = @Index(name = "ix_ingredients_recette", columnList = "recette_id"))
@Getter
@NoArgsConstructor
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Ingredient extends BaseAbstractPersistable<Long> {
    private static final int TEXTE_MAX_LENGTH = 300;

    @NotNull(message = "Le texte de l'ingrédient est obligatoire.")
    @Size(min = 1, max = TEXTE_MAX_LENGTH, message = "Le texte de l'ingrédient ne doit pas dépasser " + TEXTE_MAX_LENGTH + " caractères.")
    @Pattern(regexp = Contraintes.UNE_LIGNE, message = "Le texte de l'ingrédient ne doit pas être vide ni contenir de retour à la ligne.")
    @Column(name = "texte", length = TEXTE_MAX_LENGTH, nullable = false)
    @ToString.Include
    private String texte;

    @NotNull(message = "La recette est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recette_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ingredients_recette"))
    private Recette recette;

}
