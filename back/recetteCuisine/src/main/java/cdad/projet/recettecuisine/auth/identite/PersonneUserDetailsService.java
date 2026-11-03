package cdad.projet.recettecuisine.auth.identite;

import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;

import java.util.Locale;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PersonneUserDetailsService implements UserDetailsService {
    private final PersonneRepository personnes;

    public PersonneUserDetailsService(PersonneRepository personnes) { this.personnes = personnes; }

    /** Politique du projet : adresses de connexion sans espaces périphériques et insensibles à la casse. */
    public static String normalizeMail(String mail) {
        return mail == null ? null : mail.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        return personnes.findByAdresseMail(normalizeMail(username)).map(PersonnePrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("Identifiants invalides."));
    }

    /** Rechargement du compte à chaque requête Bearer : suppression/archivage prennent effet immédiatement. */
    @Transactional(readOnly = true)
    public PersonnePrincipal loadById(Long id) {
        return personnes.findById(id).map(PersonnePrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("Compte introuvable."));
    }
}
