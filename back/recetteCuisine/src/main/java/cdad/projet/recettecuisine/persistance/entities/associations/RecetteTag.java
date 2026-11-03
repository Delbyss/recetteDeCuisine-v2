package cdad.projet.recettecuisine.persistance.entities.associations;

import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.persistance.commons.BaseCompositePersistable;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "recette_tags",
        indexes = @Index(name = "ix_recette_tags_tag", columnList = "tag_id"))
@Getter
@NoArgsConstructor
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class RecetteTag extends BaseCompositePersistable<CompositeId2Long> {
    @EmbeddedId
    private CompositeId2Long id = new CompositeId2Long();

    @NotNull(message = "La recette est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("cle1")
    @JoinColumn(name = "recette_id", nullable = false, foreignKey = @ForeignKey(name = "fk_recette_tags_recette"))
    private Recette recette;

    @NotNull(message = "Le tag est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("cle2")
    @JoinColumn(name = "tag_id", nullable = false, foreignKey = @ForeignKey(name = "fk_recette_tags_tag"))
    private Tag tag;

}
