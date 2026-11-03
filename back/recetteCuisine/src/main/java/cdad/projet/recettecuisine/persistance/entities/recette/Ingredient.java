package cdad.projet.recettecuisine.persistance.entities.recette;

import cdad.projet.recettecuisine.persistance.commons.BaseAbstractPersistable;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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

    @NotBlank(message = "Le texte de l'ingrédient est obligatoire.")
    @Size(max = TEXTE_MAX_LENGTH, message = "Le texte de l'ingrédient ne doit pas dépasser " + TEXTE_MAX_LENGTH + " caractères.")
    @Column(name = "texte", length = TEXTE_MAX_LENGTH, nullable = false)
    @ToString.Include
    private String texte;

    @NotNull(message = "La recette est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recette_id", nullable = false, foreignKey = @ForeignKey(name = "fk_ingredients_recette"))
    private Recette recette;

}
