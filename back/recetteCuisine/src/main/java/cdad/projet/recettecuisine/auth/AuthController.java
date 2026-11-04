package cdad.projet.recettecuisine.auth;

import cdad.projet.recettecuisine.api.dtos.personne.PersonneCompteDto;
import cdad.projet.recettecuisine.api.mappers.PersonneMapper;
import cdad.projet.recettecuisine.auth.AuthService.Session;
import cdad.projet.recettecuisine.auth.config.AuthProperties;
import cdad.projet.recettecuisine.auth.dtos.ConnexionDto;
import cdad.projet.recettecuisine.auth.dtos.TokenDto;
import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.auth.refresh.RefreshTokenService.RejectedRefreshToken;
import cdad.projet.recettecuisine.service.PersonneService;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** HTTP seulement : lit le cookie de refresh, pose l'en-tête Authorization et le cookie. La logique est dans AuthService. */
@RestController
@RequestMapping("/api/v1/auth/")
public class AuthController {
    public static final String REFRESH_COOKIE = "recette_refresh";
    private final AuthService auth;
    private final AuthProperties properties;
    private final CurrentPersonne current;
    private final PersonneService personnes;
    private final PersonneMapper mapper;

    public AuthController(AuthService auth, AuthProperties properties, CurrentPersonne current,
            PersonneService personnes, PersonneMapper mapper) {
        this.auth = auth;
        this.properties = properties;
        this.current = current;
        this.personnes = personnes;
        this.mapper = mapper;
    }

    @PostMapping(value = "login/", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TokenDto> login(@Valid @RequestBody ConnexionDto dto, HttpServletRequest request) {
        return respond(auth.login(dto.getAdresseMail(), dto.getMotDePasse()), request);
    }

    @PostMapping(value = "refresh/", consumes = MediaType.APPLICATION_JSON_VALUE)
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(type = "object", example = "{}")))
    public ResponseEntity<TokenDto> refresh(@CookieValue(name = REFRESH_COOKIE, required = false) String refresh,
            HttpServletRequest request, HttpServletResponse response) {
        try {
            return respond(auth.refresh(refresh), request);
        } catch (RejectedRefreshToken error) {
            response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO, request).toString());
            throw error; // même ProblemDetail 401 que les autres échecs d'authentification ; pas de catch technique global.
        }
    }

    @GetMapping("me/")
    public ResponseEntity<PersonneCompteDto> me() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(mapper.toCompteDto(personnes.getById(current.id())));
    }

    /** Révoque la famille de refresh. Le jeton d'accès déjà émis reste valable jusqu'à son expiration. */
    @PostMapping(value = "logout/", consumes = MediaType.APPLICATION_JSON_VALUE)
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(type = "object", example = "{}")))
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> logout(@CookieValue(name = REFRESH_COOKIE, required = false) String refresh,
            HttpServletRequest request) {
        auth.logout(refresh);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO, request).toString()).build();
    }

    /** Jeton d'accès dans l'en-tête et le JSON ; refresh token seulement dans le cookie HttpOnly. */
    private ResponseEntity<TokenDto> respond(Session session, HttpServletRequest request) {
        var access = session.access();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + access.value())
                .header(HttpHeaders.SET_COOKIE, refreshCookie(session.refreshToken(), properties.refreshTtl(), request).toString())
                .body(new TokenDto(access.value(), "Bearer", access.expiresAt()));
    }

    private ResponseCookie refreshCookie(String value, Duration maxAge, HttpServletRequest request) {
        return ResponseCookie.from(REFRESH_COOKIE, value).httpOnly(true)
                .secure(properties.secureCookie() || request.isSecure()).sameSite("Strict")
                .path(request.getContextPath() + "/api/v1/auth/").maxAge(maxAge).build();
    }
}
