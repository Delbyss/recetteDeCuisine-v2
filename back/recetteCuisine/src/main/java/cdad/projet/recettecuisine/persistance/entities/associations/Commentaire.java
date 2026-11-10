package cdad.projet.recettecuisine.persistance.entities.associations;

import cdad.projet.recettecuisine.persistance.commons.BaseAbstractPersistable;
import cdad.projet.recettecuisine.persistance.commons.Horodatage;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import jakarta.persistence.*;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Message libre sur une recette, distinct de l'avis (la note) : plusieurs par personne, permis sur sa propre recette,
 * jamais modifié. Supprimer un commentaire efface son texte mais garde la ligne (supprime = true), pour que le site
 * affiche « commentaire supprimé » à sa place dans la discussion.
 */
@Entity
@Table(name = "commentaires", indexes = @Index(name = "ix_commentaires_recette", columnList = "recette_id"))
@Getter
@NoArgsConstructor
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Commentaire extends BaseAbstractPersistable<Long> {
    @NotNull(message = "L'auteur est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "auteur_id", nullable = false, foreignKey = @ForeignKey(name = "fk_commentaires_auteur"))
    private Personne auteur;

    @NotNull(message = "La recette est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recette_id", nullable = false, foreignKey = @ForeignKey(name = "fk_commentaires_recette"))
    private Recette recette;

    private static final int TEXTE_MAX_LENGTH = 2000;

    /** Null seulement une fois le commentaire supprimé. */
    @Size(min = 1, max = TEXTE_MAX_LENGTH, message = "Le commentaire ne doit pas dépasser " + TEXTE_MAX_LENGTH + " caractères.")
    @Column(name = "texte", length = TEXTE_MAX_LENGTH, nullable = true)
    @ToString.Include
    private String texte;

    @Column(name = "date_commentaire", nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    @ToString.Include
    private Instant dateCommentaire;

    @Column(name = "supprime", nullable = false)
    @Setter(AccessLevel.NONE)
    @ToString.Include
    private boolean supprime;

    /** Le texte est effacé (il ne doit plus être lisible), la ligne reste. */
    public void supprimer() {
        supprime = true;
        texte = null;
    }

    @AssertTrue(message = "Le commentaire est obligatoire.")
    @Transient
    public boolean isTexteCoherent() {
        return supprime || texte != null && !texte.isBlank();
    }

    @PrePersist
    private void avantCreation() {
        dateCommentaire = Horodatage.maintenant();
    }
}
