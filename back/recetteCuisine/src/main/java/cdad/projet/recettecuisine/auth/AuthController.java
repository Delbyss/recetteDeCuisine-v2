package cdad.projet.recettecuisine.auth;

import cdad.projet.recettecuisine.api.dtos.personne.PersonneCompteDto;
import cdad.projet.recettecuisine.api.mappers.PersonneMapper;
import cdad.projet.recettecuisine.auth.config.AuthProperties;
import cdad.projet.recettecuisine.auth.dtos.ConnexionDto;
import cdad.projet.recettecuisine.auth.dtos.TokenDto;
import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.auth.identite.PersonnePrincipal;
import cdad.projet.recettecuisine.auth.jwt.JwtUtils;
import cdad.projet.recettecuisine.auth.refresh.RefreshTokenService;
import cdad.projet.recettecuisine.service.PersonneService;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

/** Même organisation que last-projet : AuthenticationManager, JWT court et refresh avec rotation. */
@RestController
@RequestMapping("/api/v1/auth/")
public class AuthController {
    public static final String REFRESH_COOKIE = "recette_refresh";
    private final AuthenticationManager authentication;
    private final JwtUtils jwt;
    private final RefreshTokenService refreshTokens;
    private final AuthProperties properties;
    private final CurrentPersonne current;
    private final PersonneService personnes;
    private final PersonneMapper mapper;

    public AuthController(AuthenticationManager authentication, JwtUtils jwt, RefreshTokenService refreshTokens,
            AuthProperties properties, CurrentPersonne current, PersonneService personnes, PersonneMapper mapper) {
        this.authentication = authentication;
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
        this.properties = properties;
        this.current = current;
        this.personnes = personnes;
        this.mapper = mapper;
    }

    @PostMapping(value = "login/", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TokenDto> login(@Valid @RequestBody ConnexionDto dto, HttpServletRequest request) {
        if (dto.getMotDePasse().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Identifiants invalides.");
        }
        var auth = authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                dto.getAdresseMail(), dto.getMotDePasse()));
        var principal = (PersonnePrincipal) auth.getPrincipal();
        return tokens(refreshTokens.createToken(principal.getId()), request);
    }

    @PostMapping(value = "refresh/", consumes = MediaType.APPLICATION_JSON_VALUE)
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(type = "object", example = "{}")))
    public ResponseEntity<TokenDto> refresh(@CookieValue(name = REFRESH_COOKIE, required = false) String refresh,
            HttpServletRequest request, HttpServletResponse response) {
        try {
            return tokens(refreshTokens.rotate(refresh), request);
        } catch (RefreshTokenService.RejectedRefreshToken error) {
            response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO, request).toString());
            throw error; // même ProblemDetail 401 que les autres échecs d'authentification ; pas de catch technique global.
        }
    }

    @GetMapping("me/")
    public ResponseEntity<PersonneCompteDto> me() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(mapper.toCompteDto(personnes.getById(current.id())));
    }

    /** Révoque la famille de refresh. Le JWT déjà émis reste valable jusqu'à son expiration. */
    @PostMapping(value = "logout/", consumes = MediaType.APPLICATION_JSON_VALUE)
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(type = "object", example = "{}")))
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> logout(@CookieValue(name = REFRESH_COOKIE, required = false) String refresh,
            HttpServletRequest request) {
        refreshTokens.revokeFamily(refresh);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO, request).toString()).build();
    }

    private ResponseEntity<TokenDto> tokens(RefreshTokenService.IssuedToken refresh, HttpServletRequest request) {
        var access = jwt.generateToken(refresh.personneId());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + access.value())
                .header(HttpHeaders.SET_COOKIE, refreshCookie(refresh.rawToken(), properties.refreshTtl(), request).toString())
                .body(new TokenDto(access.value(), "Bearer", access.expiresAt()));
    }

    private ResponseCookie refreshCookie(String value, Duration maxAge, HttpServletRequest request) {
        return ResponseCookie.from(REFRESH_COOKIE, value).httpOnly(true)
                .secure(properties.secureCookie() || request.isSecure()).sameSite("Strict")
                .path(request.getContextPath() + "/api/v1/auth/").maxAge(maxAge).build();
    }
}
