package cdad.projet.recettecuisine.auth.access;

import cdad.projet.recettecuisine.auth.config.AuthOriginFilter;
import cdad.projet.recettecuisine.auth.config.SecurityErrorHandlers;
import cdad.projet.recettecuisine.auth.identite.PersonneUserDetailsService;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Aucun cookie/session n'authentifie une requête métier : seulement Authorization: Bearer. */
public class AccessTokenFilter extends OncePerRequestFilter {
    private final AccessTokenService accessTokens;
    private final PersonneUserDetailsService users;

    public AccessTokenFilter(AccessTokenService accessTokens, PersonneUserDetailsService users) {
        this.accessTokens = accessTokens;
        this.users = users;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Un ancien Bearer ajouté automatiquement par le client ne doit pas bloquer son renouvellement.
        return AuthOriginFilter.CREDENTIAL_ROUTES.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        // Un ancien Basic/Digest n'authentifie rien, mais ne doit pas bloquer une route permitAll.
        // Le schéma Bearer, même sans jeton, reste soumis à une validation stricte.
        if (header != null && (header.equalsIgnoreCase("Bearer") || header.regionMatches(true, 0, "Bearer ", 0, 7))) {
            try {
                if (header.length() <= 7) throw new BadCredentialsException("Jeton requis.");
                Long id;
                try {
                    id = accessTokens.getPersonneId(header.substring(7));
                } catch (JwtException | IllegalArgumentException error) {
                    throw new BadCredentialsException("Jeton invalide.");
                }
                var principal = users.loadById(id);
                if (!principal.isEnabled()) throw new BadCredentialsException("Compte inactif.");
                principal.eraseCredentials();
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                        principal, null, principal.getAuthorities()));
                SecurityContextHolder.setContext(context);
            } catch (AuthenticationException error) {
                SecurityContextHolder.clearContext();
                SecurityErrorHandlers.unauthenticated().commence(request, response, new BadCredentialsException("Jeton invalide."));
                return;
            } catch (RuntimeException error) {
                SecurityContextHolder.clearContext();
                SecurityErrorHandlers.unexpected(request, response, error);
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
