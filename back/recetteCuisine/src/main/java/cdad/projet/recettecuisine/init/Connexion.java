package cdad.projet.recettecuisine.init;

import cdad.projet.recettecuisine.auth.identite.PersonnePrincipal;
import cdad.projet.recettecuisine.persistance.entities.Personne;

import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Agit au nom d'une personne, comme si elle était connectée : CurrentPersonne la retrouve, les droits des services
 * s'appliquent (propriétaire, visibilité). Même identité que celle posée par le filtre du jeton d'accès.
 */
final class Connexion {
    private Connexion() {}

    static void enTantQue(Personne personne, Runnable actions) {
        var principal = new PersonnePrincipal(personne);
        principal.eraseCredentials();
        var contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of()));
        SecurityContextHolder.setContext(contexte);
        try {
            actions.run();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
