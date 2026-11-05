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

/** Une vue : la personne a regardé la recette (historique et compteur nombreVues). Les favoris sont à part (Favori). */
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

    /** Dernière fois que la personne a regardé la recette (une seule ligne par personne et par recette). */
    @NotNull(message = "La date de la vue est obligatoire.")
    @Column(name = "date_derniere_vue", nullable = false)
    @ToString.Include
    private Instant dateDerniereVue;

    /** Première vue ou retour sur la recette : seule la date change. */
    public void enregistrerVue() {
        dateDerniereVue = Instant.now();
    }
}
