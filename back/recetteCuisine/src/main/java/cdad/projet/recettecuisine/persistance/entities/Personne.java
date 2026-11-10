package cdad.projet.recettecuisine.persistance.entities;

import cdad.projet.recettecuisine.persistance.entities.recette.Recette;

import cdad.projet.recettecuisine.persistance.commons.BaseAbstractPersistable;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "personnes", indexes = @Index(name = "ix_personnes_img", columnList = "img_id"),
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_personnes_adresse_mail", columnNames = "adresse_mail"),
                @UniqueConstraint(name = "uk_personnes_pseudo", columnNames = "pseudo")
        })
@Getter
@NoArgsConstructor
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Personne extends BaseAbstractPersistable<Long> {
    /** Aucun espace, même au milieu (pseudo, mail) ; ceux du début et de la fin sont déjà retirés à la lecture du JSON. */
    private static final String SANS_ESPACE = "^\\S+$";

    private static final int PSEUDO_MAX_LENGTH = 50;

    @NotNull(message = "Le pseudo est obligatoire.")
    @Size(min = 1, max = PSEUDO_MAX_LENGTH, message = "Le pseudo ne doit pas dépasser " + PSEUDO_MAX_LENGTH + " caractères.")
    @Pattern(regexp = SANS_ESPACE, message = "Le pseudo ne doit pas contenir d'espace.")
    @Column(name = "pseudo", length = PSEUDO_MAX_LENGTH, nullable = false)
    @ToString.Include
    private String pseudo;

    private static final int ADRESSE_MAIL_MAX_LENGTH = 254;

    @NotNull(message = "L'adresse mail est obligatoire.")
    @Email(message = "L'adresse mail doit être valide.")
    @Size(min = 1, max = ADRESSE_MAIL_MAX_LENGTH, message = "L'adresse mail ne doit pas dépasser " + ADRESSE_MAIL_MAX_LENGTH + " caractères.")
    @Pattern(regexp = SANS_ESPACE, message = "L'adresse mail ne doit pas contenir d'espace.")
    @Column(name = "adresse_mail", length = ADRESSE_MAIL_MAX_LENGTH, nullable = false)
    private String adresseMail;

    private static final int MOT_DE_PASSE_MAX_LENGTH = 255;

    /** Contient un hachage, jamais le mot de passe en clair. */
    @NotBlank(message = "Le hachage du mot de passe est obligatoire.")
    @Size(max = MOT_DE_PASSE_MAX_LENGTH, message = "Le hachage du mot de passe ne doit pas dépasser " + MOT_DE_PASSE_MAX_LENGTH + " caractères.")
    @Column(name = "mot_de_passe", length = MOT_DE_PASSE_MAX_LENGTH, nullable = false)
    private String motDePasse;

    /** Null = aucune image. */
    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "img_id", nullable = true, foreignKey = @ForeignKey(name = "fk_personnes_img"))
    private Img img;


    @OneToMany(mappedBy = "auteur")
    private List<Recette> recettes = new ArrayList<>();

    @OneToMany(mappedBy = "proprietaire")
    private List<Img> images = new ArrayList<>();

    @OneToMany(mappedBy = "personne")
    private List<Avis> avis = new ArrayList<>();

    @OneToMany(mappedBy = "personne")
    private List<Consultation> consultations = new ArrayList<>();

}
