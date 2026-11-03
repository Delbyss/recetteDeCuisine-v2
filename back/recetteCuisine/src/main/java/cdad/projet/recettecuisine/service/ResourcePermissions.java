package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;

import jakarta.persistence.criteria.Path;
import java.util.Objects;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Règles d'accès simples, appliquées par les services dans leur transaction, avant ET après mutation :
 * déplacer un enfant vers une autre recette ne permet pas de contourner son propriétaire.
 * Lecture : recette PUBLIC ou dont on est l'auteur. Écriture : propriétaire uniquement.
 * Les règles propres aux images (image assignable, image d'inscription) sont à redéfinir avec le module image.
 */
@Component
public class ResourcePermissions {
    private final CurrentPersonne current;

    public ResourcePermissions(CurrentPersonne current) { this.current = current; }

    /** Création : l'auteur d'une recette est toujours la personne connectée, jamais le JSON. */
    public void checkCreate(Object entity) {
        switch (entity) {
            case Personne ignored -> { } // inscription publique
            case Tag ignored -> current.id(); // tag partagé : il suffit d'être connecté
            case Recette recette -> recette.setAuteur(current.reference());
            default -> { checkWrite(entity); checkReferences(entity); }
        }
    }

    public void checkWrite(Object entity) {
        switch (entity) {
            case Personne personne -> requireOwner(personne.getId());
            case Recette recette -> requireRecipe(recette);
            case Ingredient ingredient -> requireRecipe(ingredient.getRecette());
            case Etape etape -> requireRecipe(etape.getRecette());
            case Ustensile ustensile -> requireRecipe(ustensile.getRecette());
            case RecetteTag lien -> requireRecipe(lien.getRecette());
            case Avis avis -> requireOwner(avis.getPersonne().getId());
            case Consultation vue -> requireOwner(vue.getPersonne().getId());
            case Tag ignored -> throw new AccessDeniedException("Un tag partagé ne peut pas être modifié ou supprimé directement.");
            default -> throw new IllegalStateException("Politique d'écriture non définie pour cette ressource.");
        }
    }

    /** Une référence ne doit pas pointer vers une recette invisible pour la personne connectée. */
    public void checkReferences(Object entity) {
        switch (entity) {
            case Avis avis -> requireVisibleRecipe(avis.getRecette());
            case Consultation vue -> requireVisibleRecipe(vue.getRecette());
            default -> { }
        }
    }

    public void checkRead(Object entity) {
        switch (entity) {
            case Recette recette -> requireVisibleRecipe(recette);
            case Ingredient ingredient -> requireVisibleRecipe(ingredient.getRecette());
            case Etape etape -> requireVisibleRecipe(etape.getRecette());
            case Ustensile ustensile -> requireVisibleRecipe(ustensile.getRecette());
            case RecetteTag lien -> requireVisibleRecipe(lien.getRecette());
            case Avis avis -> requireVisibleRecipe(avis.getRecette());
            case Consultation vue -> requireOwner(vue.getPersonne().getId());
            default -> { }
        }
    }

    /** Même règle que checkRead, appliquée en SQL aux listes paginées (recette ou contenu d'une recette). */
    public <T> Specification<T> visibleRecipeContent() {
        Long viewer = current.optionalId();
        return (root, query, builder) -> {
            Path<?> recette = root.getJavaType() == Recette.class ? root : root.get("recette");
            var publique = builder.equal(recette.get("etat"), EtatRecette.PUBLIC);
            return viewer == null ? publique
                    : builder.or(publique, builder.equal(recette.get("auteur").get("id"), viewer));
        };
    }

    public void requireOwner(Long owner) {
        if (owner == null || !Objects.equals(owner, current.id())) throw new AccessDeniedException("Accès interdit.");
    }

    private void requireRecipe(Recette recette) { requireOwner(recette.getAuteur().getId()); }

    /** Une recette non publique d'autrui répond 404, comme si elle n'existait pas. */
    private void requireVisibleRecipe(Recette recette) {
        Long viewer = current.optionalId();
        if (recette.getEtat() != EtatRecette.PUBLIC
                && (viewer == null || !Objects.equals(viewer, recette.getAuteur().getId()))) {
            throw new NotFoundException("Cette recette n'est pas disponible.");
        }
    }
}
