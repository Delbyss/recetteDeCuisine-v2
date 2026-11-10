package cdad.projet.recettecuisine.persistance.entities.associations;

import cdad.projet.recettecuisine.persistance.commons.BaseCompositePersistable;
import cdad.projet.recettecuisine.persistance.commons.Horodatage;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** Recette mise en favori par une personne (la sienne comprise) ; privé : seule la personne le voit. */
@Entity
@Table(name = "favoris", indexes = @Index(name = "ix_favoris_recette", columnList = "recette_id"))
@Getter
@NoArgsConstructor
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Favori extends BaseCompositePersistable<CompositeId2Long> {
    @EmbeddedId
    private CompositeId2Long id = new CompositeId2Long();

    @NotNull(message = "La personne est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("cle1")
    @JoinColumn(name = "personne_id", nullable = false, foreignKey = @ForeignKey(name = "fk_favoris_personne"))
    private Personne personne;

    @NotNull(message = "La recette est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("cle2")
    @JoinColumn(name = "recette_id", nullable = false, foreignKey = @ForeignKey(name = "fk_favoris_recette"))
    private Recette recette;

    @Column(name = "date_ajout", nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    @ToString.Include
    private Instant dateAjout;

    @PrePersist
    private void avantCreation() {
        dateAjout = Horodatage.maintenant();
    }
}
