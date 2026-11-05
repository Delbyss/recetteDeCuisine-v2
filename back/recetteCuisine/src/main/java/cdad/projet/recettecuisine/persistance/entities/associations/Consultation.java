package cdad.projet.recettecuisine.persistance.entities.associations;

import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.commons.BaseCompositePersistable;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "consultations",
        indexes = {
                @Index(name = "ix_consultations_recette", columnList = "recette_id"),
                @Index(name = "ix_consultations_historique", columnList = "personne_id,date_derniere_vue")
        })
@Getter
@NoArgsConstructor
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Consultation extends BaseCompositePersistable<CompositeId2Long> {
    @EmbeddedId
    private CompositeId2Long id = new CompositeId2Long();

    @NotNull(message = "La personne est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("cle1")
    @JoinColumn(name = "personne_id", nullable = false, foreignKey = @ForeignKey(name = "fk_consultations_personne"))
    private Personne personne;

    @NotNull(message = "La recette est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("cle2")
    @JoinColumn(name = "recette_id", nullable = false, foreignKey = @ForeignKey(name = "fk_consultations_recette"))
    private Recette recette;

    /** Null permet un favori depuis une liste, sans ajouter de vue +1 a la recette. */
    @Column(name = "date_derniere_vue", nullable = true)
    @ToString.Include
    private Instant dateDerniereVue;

    @Column(name = "favori", nullable = false)
    @ToString.Include
    private boolean favori;

    /** À appeler lors d'une vraie vue, pas lors d'un simple changement de favori. */
    public void enregistrerVue() {
        dateDerniereVue = Instant.now();
    }
}
