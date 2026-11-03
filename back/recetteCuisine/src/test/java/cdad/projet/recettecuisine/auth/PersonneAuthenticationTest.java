package cdad.projet.recettecuisine.auth;

import cdad.projet.recettecuisine.auth.config.ApiSecurityConfig;
import cdad.projet.recettecuisine.auth.identite.PersonnePrincipal;
import cdad.projet.recettecuisine.auth.identite.PersonneUserDetailsService;

import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PersonneAuthenticationTest {
    @Test
    void usesNormalizedMailBcryptAndStableIdAndErasesTheHashFromThePrincipal() {
        var repository = mock(PersonneRepository.class);
        var config = new ApiSecurityConfig();
        var passwords = config.passwordEncoder();
        var person = new Personne();
        person.setId(12L);
        person.setAdresseMail("test@example.com");
        person.setMotDePasse(passwords.encode("MotDePasse123!"));
        when(repository.findByAdresseMail("test@example.com")).thenReturn(Optional.of(person));
        var users = new PersonneUserDetailsService(repository);
        var manager = config.authenticationManager(users, passwords);
        var auth = manager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(" TEST@EXAMPLE.COM ", "MotDePasse123!"));
        var principal = (PersonnePrincipal) auth.getPrincipal();
        assertEquals(12L, principal.getId());
        assertNull(principal.getPassword());
        assertNull(auth.getCredentials());
        assertFalse(principal.toString().contains(person.getMotDePasse()));
        assertThrows(BadCredentialsException.class, () -> manager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("test@example.com", "incorrect")));
        person.setArchive(true);
        assertThrows(DisabledException.class, () -> manager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("test@example.com", "MotDePasse123!")));
        assertThrows(UsernameNotFoundException.class, () -> users.loadUserByUsername("absent@example.com"));
    }
}
