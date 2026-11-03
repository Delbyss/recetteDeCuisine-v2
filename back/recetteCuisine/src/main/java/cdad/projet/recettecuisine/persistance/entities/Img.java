package cdad.projet.recettecuisine.persistance.entities;

import cdad.projet.recettecuisine.persistance.commons.BaseAbstractPersistable;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.persistance.enums.TypeImage;
import jakarta.persistence.*;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.Formula;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** Rôle et fichier gérés séparément de l'accès public, dérivé des références actives. */
@Entity
@Table(name = "images", indexes = @Index(name = "ix_images_proprietaire", columnList = "proprietaire_id"))
@Getter
@NoArgsConstructor
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Img extends BaseAbstractPersistable<Long> {
    /** Null pour une image STANDARD système ; pas de faux compte avec ID 0. */
    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "proprietaire_id", nullable = true, foreignKey = @ForeignKey(name = "fk_images_proprietaire"))
    private Personne proprietaire;

    @NotNull(message = "Le rôle de l'image est obligatoire.")
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    @ToString.Include
    private RoleImage role;

    /** Calcul SQL, jamais un booléen modifiable par le client ni un compteur à synchroniser.
     * Seuls les profils et recettes PUBLIC rendent une image personnelle publique.
     */
    @Formula("(role = 'STANDARD' or exists (select 1 from personnes p where p.img_id = id) or exists (select 1 from recettes r where r.img_id = id and r.etat = 'PUBLIC'))")
    @Setter(AccessLevel.NONE)
    private boolean publicAccessible;

    public boolean isPublicAccessible() { return role == RoleImage.STANDARD || publicAccessible; }

    private static final int CLE_FICHIER_LENGTH = 40;
    @Size(max = CLE_FICHIER_LENGTH, message = "La clé du fichier ne doit pas dépasser " + CLE_FICHIER_LENGTH + " caractères.")
    @Column(name = "cle_fichier", length = CLE_FICHIER_LENGTH, unique = true)
    private String cleFichier;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", length = 10)
    private TypeImage type;

    @ToString.Include
    private Instant dateCreation;

    @Column(name = "archive", nullable = false)
    @ToString.Include
    private boolean archive;

    @AssertTrue(message = "Une image standard doit être système et une image personnelle doit avoir un propriétaire.")
    @Transient
    public boolean isProprietaireCoherent() {
        return role == RoleImage.STANDARD ? proprietaire == null : role != RoleImage.PERSONNELLE || proprietaire != null;
    }

    @PrePersist
    private void avantCreation() {
        if (dateCreation == null) dateCreation = Instant.now();
    }
}
