package cdad.projet.recettecuisine.persistance.entities.recette;

import cdad.projet.recettecuisine.persistance.commons.BaseAbstractPersistable;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "tags", uniqueConstraints = @UniqueConstraint(name = "uk_tags_nom", columnNames = "nom"))
@Getter
@NoArgsConstructor
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Tag extends BaseAbstractPersistable<Long> {
    private static final int NOM_MAX_LENGTH = 50;

    /** Unicité exacte pour l'instant : casse/normalisation à décider. */
    @NotBlank(message = "Le nom du tag est obligatoire.")
    @Size(max = NOM_MAX_LENGTH, message = "Le nom du tag ne doit pas dépasser " + NOM_MAX_LENGTH + " caractères.")
    @Column(name = "nom", length = NOM_MAX_LENGTH, nullable = false)
    @ToString.Include
    private String nom;

    @OneToMany(mappedBy = "tag")
    private List<RecetteTag> recettes = new ArrayList<>();

}
