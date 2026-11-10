package cdad.projet.recettecuisine.service.commons.exceptions;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** Conflits identifiés : mêmes messages pour les contrôles de service et les contraintes SQL connues. */
public enum KnownConflict {
    MAIL("uk_personnes_adresse_mail", "Cette adresse mail est déjà utilisée."),
    PSEUDO("uk_personnes_pseudo", "Ce pseudo est déjà utilisé."),
    TAG_NAME("uk_tags_nom", "Ce tag vient d'être créé par une autre requête. Réessayez pour le réutiliser."),
    /** Tag supprimé (plus utilisé) pendant qu'une autre requête le liait à sa recette, ou l'inverse : réessayer suffit. */
    TAG_LINK("fk_recette_tags_tag", "Un tag de cette recette vient d'être modifié par une autre requête. Réessayez."),
    REVIEW("avis_pkey", "Vous avez déjà laissé un avis sur cette recette."),
    FAVORI("favoris_pkey", "Cette recette vient d'être ajoutée à vos favoris par une autre requête."),
    RECIPE_TAG("recette_tags_pkey", "Ce tag est déjà associé à cette recette."),
    STEP_ORDER("uk_etapes_recette_ordre", "Cet ordre est déjà utilisé dans cette recette.");

    private final String constraintName;
    private final String clientMessage;

    KnownConflict(String constraintName, String clientMessage) {
        this.constraintName = constraintName;
        this.clientMessage = clientMessage;
    }

    public String clientMessage() { return clientMessage; }

    public ConflictException exception() { return new ConflictException(clientMessage); }

    /** Les noms *_pkey sont ceux des PK générées par PostgreSQL pour les tables d'association. */
    public static Optional<KnownConflict> fromConstraint(String name) {
        if (name == null) return Optional.empty();
        String normalized = name.toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).filter(conflict -> conflict.constraintName.equals(normalized)).findFirst();
    }
}
