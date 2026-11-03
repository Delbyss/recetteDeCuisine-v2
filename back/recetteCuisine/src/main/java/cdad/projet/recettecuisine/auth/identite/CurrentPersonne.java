package cdad.projet.recettecuisine.auth.identite;

import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** L'identité provient du JWT vérifié et du compte actif chargé par le filtre, jamais du JSON métier. */
@Component
public class CurrentPersonne {
    private final PersonneRepository personnes;

    public CurrentPersonne(PersonneRepository personnes) { this.personnes = personnes; }

    public Long optionalId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof PersonnePrincipal principal
                && principal.isEnabled() ? principal.getId() : null;
    }

    public Long id() {
        var id = optionalId();
        if (id == null) throw new AuthenticationCredentialsNotFoundException("Authentification nécessaire.");
        return id;
    }

    public Personne reference() { return personnes.getReferenceById(id()); }
}
