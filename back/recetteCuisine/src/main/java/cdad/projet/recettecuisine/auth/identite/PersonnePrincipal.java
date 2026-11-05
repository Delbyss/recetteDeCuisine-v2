package cdad.projet.recettecuisine.auth.identite;

import cdad.projet.recettecuisine.persistance.entities.Personne;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** Identité Spring stable : jamais une entité JPA ni un mot de passe brut. */
public final class PersonnePrincipal implements UserDetails, CredentialsContainer {
    @Serial private static final long serialVersionUID = 1L;
    private final Long id;
    private final String adresseMail;
    private String password;

    public PersonnePrincipal(Personne personne) {
        id = personne.getId();
        adresseMail = personne.getAdresseMail();
        password = personne.getMotDePasse();
    }

    public Long getId() { return id; }
    @Override public String getUsername() { return adresseMail; }
    @Override public String getPassword() { return password; }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return List.of(); }
    @Override public void eraseCredentials() { password = null; }
    @Override public String toString() { return "PersonnePrincipal[id=" + id + "]"; }
}
