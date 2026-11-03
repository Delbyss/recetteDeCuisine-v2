package cdad.projet.recettecuisine.auth.refresh;

import cdad.projet.recettecuisine.persistance.entities.Personne;

import cdad.projet.recettecuisine.persistance.commons.BaseAbstractPersistable;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/** Jeton technique opaque ; aucune route CRUD et aucun jeton brut en base ou dans toString. */
@Entity
@Table(name = "refresh_tokens", uniqueConstraints = @UniqueConstraint(name = "uk_refresh_token_hash", columnNames = "token_hash"),
        indexes = {@Index(name = "ix_refresh_family", columnList = "family"), @Index(name = "ix_refresh_personne", columnList = "personne_id")})
@Getter
@Setter
@NoArgsConstructor
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class RefreshToken extends BaseAbstractPersistable<Long> {
    private static final int HASH_LENGTH = 64;
    @NotBlank(message = "Le hachage du jeton est obligatoire.")
    @Size(min = HASH_LENGTH, max = HASH_LENGTH, message = "Le hachage du jeton doit contenir " + HASH_LENGTH + " caractères.")
    @Column(name = "token_hash", nullable = false, length = HASH_LENGTH)
    private String tokenHash;

    @NotNull(message = "Le compte du jeton est obligatoire.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "personne_id", nullable = false, foreignKey = @ForeignKey(name = "fk_refresh_personne"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Personne personne;

    private static final int FAMILY_LENGTH = 36;
    @NotBlank(message = "La famille du jeton est obligatoire.")
    @Size(min = FAMILY_LENGTH, max = FAMILY_LENGTH, message = "La famille du jeton doit contenir " + FAMILY_LENGTH + " caractères.")
    @Column(nullable = false, length = FAMILY_LENGTH)
    private String family;

    @NotNull(message = "La date de création du jeton est obligatoire.")
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @NotNull(message = "La date d'expiration du jeton est obligatoire.")
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean revoked;
}
