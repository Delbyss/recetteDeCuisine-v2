package cdad.projet.recettecuisine.persistance.entities.associations;

import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.commons.BaseCompositePersistable;
import cdad.projet.recettecuisine.persistance.commons.Horodatage;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "avis",
        indexes = @Index(name = "ix_avis_recette", columnList = "recette_id"))
@Getter
@NoArgsConstructor
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Avis extends BaseCompositePersistable<CompositeId2Long> {
    @EmbeddedId
    private CompositeId2Long id = new CompositeId2Long();

    @NotNull(message = "La personne est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("cle1")
    @JoinColumn(name = "personne_id", nullable = false, foreignKey = @ForeignKey(name = "fk_avis_personne"))
    private Personne personne;

    @NotNull(message = "La recette est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("cle2")
    @JoinColumn(name = "recette_id", nullable = false, foreignKey = @ForeignKey(name = "fk_avis_recette"))
    private Recette recette;

    private static final int ETOILES_MIN = 1;
    private static final int ETOILES_MAX = 5;

    @NotNull(message = "Le nombre d'étoiles est obligatoire.")
    @Min(value = ETOILES_MIN, message = "Le nombre d'étoiles doit être au moins égal à " + ETOILES_MIN + ".")
    @Max(value = ETOILES_MAX, message = "Le nombre d'étoiles ne doit pas dépasser " + ETOILES_MAX + ".")
    @Column(name = "etoiles", nullable = false)
    @ToString.Include
    private Integer etoiles;

    private static final int TEXTE_MAX_LENGTH = 2000;

    /** Avis écrit, facultatif : une note peut être donnée sans texte. */
    @Size(max = TEXTE_MAX_LENGTH, message = "Le texte de l'avis ne doit pas dépasser " + TEXTE_MAX_LENGTH + " caractères.")
    @Column(name = "texte", length = TEXTE_MAX_LENGTH, nullable = true)
    @ToString.Include
    private String texte;

    /** Date de création, puis de la dernière modification. */
    @NotNull(message = "La date de l'avis est obligatoire.")
    @Column(name = "date_avis", nullable = false)
    @Setter(AccessLevel.NONE)
    @ToString.Include
    private Instant dateAvis;

    @PrePersist
    @PreUpdate
    private void dater() {
        dateAvis = Horodatage.maintenant();
    }
}
