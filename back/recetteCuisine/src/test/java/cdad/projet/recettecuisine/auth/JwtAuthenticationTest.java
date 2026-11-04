package cdad.projet.recettecuisine.auth;

import cdad.projet.recettecuisine.auth.config.ApiSecurityConfig;
import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.auth.identite.PersonnePrincipal;
import cdad.projet.recettecuisine.auth.identite.PersonneUserDetailsService;
import cdad.projet.recettecuisine.auth.refresh.RefreshToken;
import cdad.projet.recettecuisine.auth.refresh.RefreshTokenRepository;
import cdad.projet.recettecuisine.auth.refresh.RefreshTokenServiceImpl;

import cdad.projet.recettecuisine.api.erreurs.ApiProblemResponses;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.api.controllers.associations.ConsultationController;
import cdad.projet.recettecuisine.persistance.repositories.associations.ConsultationRepository;
import cdad.projet.recettecuisine.service.associations.ConsultationServiceImpl;
import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.persistance.repositories.recette.EtapeRepository;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.api.erreurs.GlobalExceptionHandler;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.api.controllers.ImgController;
import cdad.projet.recettecuisine.persistance.repositories.ImgRepository;
import cdad.projet.recettecuisine.service.img.ImgServiceImpl;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.api.controllers.recette.IngredientController;
import cdad.projet.recettecuisine.persistance.repositories.recette.IngredientRepository;
import cdad.projet.recettecuisine.service.recette.IngredientServiceImpl;
import cdad.projet.recettecuisine.service.InscriptionServiceImpl;
import cdad.projet.recettecuisine.api.mappers.commons.JpaEntityReferences;
import cdad.projet.recettecuisine.api.config.JwtOpenApiConfiguration;
import cdad.projet.recettecuisine.auth.access.AccessTokenServiceImpl;
import cdad.projet.recettecuisine.service.img.LocalImageStorage;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import cdad.projet.recettecuisine.api.config.OpenApiConfiguration;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.api.controllers.PersonneController;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;
import cdad.projet.recettecuisine.service.PersonneServiceImpl;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.service.recette.RecetteContenuUpdater;
import cdad.projet.recettecuisine.api.controllers.recette.RecetteController;
import cdad.projet.recettecuisine.service.recette.RecettePublication;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;
import cdad.projet.recettecuisine.service.recette.RecetteServiceImpl;
import cdad.projet.recettecuisine.service.ResourcePermissions;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.api.controllers.recette.TagController;
import cdad.projet.recettecuisine.persistance.repositories.recette.TagRepository;
import cdad.projet.recettecuisine.service.recette.TagServiceImpl;
import cdad.projet.recettecuisine.persistance.enums.TypeImage;
import cdad.projet.recettecuisine.persistance.repositories.recette.UstensileRepository;

import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.*;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import jakarta.servlet.http.Cookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Vrais filtres, JWT, authentification, rotation, services, validation et mappers.
 * Repositories simulés : ni PostgreSQL, ni preuve de flush/rollback JPA.
 */
@SpringBootTest(classes = JwtAuthenticationTest.Config.class, properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "app.auth.jwt-secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="})
@AutoConfigureMockMvc
class JwtAuthenticationTest {
    @Autowired MockMvc mvc;
    @Autowired Fixtures fixtures;
    @Autowired PasswordEncoder passwords;
    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void resetFixtures() { fixtures.reset(passwords); }

    record Client(String access, Cookie refresh) {
        String bearer() { return "Bearer " + access; }
    }

    private Client login(String mail) throws Exception {
        var result = mvc.perform(post("/api/v1/auth/login/").contentType(APPLICATION_JSON)
                .content("{\"adresseMail\":\"" + mail + "\",\"motDePasse\":\"MotDePasse123!\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(header().string("Cache-Control", containsString("no-store"))).andReturn();
        assertNull(result.getRequest().getSession(false));
        return new Client(json.readTree(result.getResponse().getContentAsString()).path("accessToken").asString(),
                result.getResponse().getCookie(AuthController.REFRESH_COOKIE));
    }

    @Test
    void loginUsesBearerNotSessionAndKeepsRefreshHttpOnly() throws Exception {
        var connected = login("ONE@EXAMPLE.COM");
        assertTrue(connected.refresh().isHttpOnly());
        assertEquals("Strict", connected.refresh().getAttribute("SameSite"));
        assertEquals("/api/v1/auth/", connected.refresh().getPath());
        assertEquals(604800, connected.refresh().getMaxAge());
        mvc.perform(get("/api/v1/auth/me/").header("Authorization", connected.bearer()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        mvc.perform(get("/api/v1/auth/me/").cookie(connected.refresh())).andExpect(status().isUnauthorized());
        var result = mvc.perform(patch("/api/v1/recettes/10/").header("Authorization", connected.bearer())
                .contentType(APPLICATION_JSON).content("{\"titre\":\"Ma soupe\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.titre").value("Ma soupe"));
        assertNull(result.andReturn().getRequest().getSession(false));
    }

    @Test
    void invalidCredentialsAndInvalidBearerAreMaskedAndDoNotAuthenticate() throws Exception {
        for (String mail : List.of("one@example.com", "absent@example.com")) {
            mvc.perform(post("/api/v1/auth/login/").contentType(APPLICATION_JSON)
                    .content("{\"adresseMail\":\"" + mail + "\",\"motDePasse\":\"SECRET\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value(ApiProblemResponses.UNAUTHENTICATED))
                    .andExpect(content().string(not(containsString("SECRET"))))
                    .andExpect(header().doesNotExist("WWW-Authenticate"));
        }
        mvc.perform(get("/api/v1/auth/me/")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me/").header("Authorization", "Bearer SECRET.invalid"))
                .andExpect(status().isUnauthorized()).andExpect(content().string(not(containsString("SECRET"))));
    }

    @Test
    void cookieEndpointsRejectForeignOriginsAndSimpleFormRequests() throws Exception {
        var client = login("one@example.com");
        for (String path : List.of("login/", "refresh/", "logout/")) {
            mvc.perform(post("/api/v1/auth/" + path).cookie(client.refresh()).contentType(APPLICATION_JSON)
                    .header("Origin", "https://evil.example").content("{}"))
                    .andExpect(status().isForbidden());
            mvc.perform(post("/api/v1/auth/" + path).cookie(client.refresh()).contentType("text/plain").content("{}"))
                    .andExpect(status().isForbidden());
            mvc.perform(post("/api/v1/auth/" + path).cookie(client.refresh()).contentType(APPLICATION_JSON)
                    .header("Sec-Fetch-Site", "same-site").content("{}"))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(post("/api/v1/auth/refresh/").cookie(client.refresh()).contentType(APPLICATION_JSON)
                .header("Origin", "http://localhost").content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    void changingOwnMailNormalizesItAndCannotTakeAnotherAccountsMail() throws Exception {
        var client = login("one@example.com");
        mvc.perform(patch("/api/v1/personnes/1/").header("Authorization", client.bearer())
                .contentType(APPLICATION_JSON).content("{\"adresseMail\":\"CHANGED@EXAMPLE.COM\"}"))
                .andExpect(status().isOk());
        assertEquals("changed@example.com", fixtures.accounts.get(1L).getAdresseMail());
        mvc.perform(get("/api/v1/auth/me/").header("Authorization", client.bearer()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.adresseMail").value("changed@example.com"));
        mvc.perform(patch("/api/v1/personnes/1/").header("Authorization", client.bearer())
                .contentType(APPLICATION_JSON).content("{\"adresseMail\":\"TWO@EXAMPLE.COM\"}"))
                .andExpect(status().isConflict());
        verify(fixtures.personnes, times(1)).save(any());
    }

    @Test
    void registrationHashesPasswordNormalizesMailAndProvidesASystemImage() throws Exception {
        mvc.perform(post("/api/v1/personnes/")
                .contentType(APPLICATION_JSON).content("""
                {"pseudo":"Nouveau","adresseMail":"NEW@EXAMPLE.COM","motDePasse":"MotDePasse123!"}
                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.adresseMail").doesNotExist())
                .andExpect(jsonPath("$.motDePasse").doesNotExist()).andExpect(jsonPath("$.imgId").isNumber());
        var person = fixtures.accounts.values().stream().filter(p -> "new@example.com".equals(p.getAdresseMail())).findFirst().orElseThrow();
        assertNotEquals("MotDePasse123!", person.getMotDePasse());
        assertTrue(passwords.matches("MotDePasse123!", person.getMotDePasse()));
        assertNull(person.getImg().getProprietaire());
        assertEquals(RoleImage.STANDARD, person.getImg().getRole());
        mvc.perform(post("/api/v1/personnes/")
                .contentType(APPLICATION_JSON).content("""
                {"pseudo":"Autre","adresseMail":"new@example.com","motDePasse":"MotDePasse123!"}
                """))
                .andExpect(status().isConflict());
        var connected = login("new@example.com");
        mvc.perform(get("/api/v1/auth/me/").header("Authorization", connected.bearer()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.adresseMail").value("new@example.com"));
    }

    @Test
    void publicProfilesDoNotExposeMailAndActivityRemainsPrivate() throws Exception {
        mvc.perform(get("/api/v1/recettes/10/")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/personnes/1/")).andExpect(status().isOk())
                .andExpect(jsonPath("$.pseudo").value("one"))
                .andExpect(jsonPath("$.adresseMail").doesNotExist()).andExpect(jsonPath("$.motDePasse").doesNotExist());
        mvc.perform(get("/api/v1/consultations/")).andExpect(status().isUnauthorized());
        var client = login("one@example.com");
        mvc.perform(get("/api/v1/consultations/").header("Authorization", client.bearer())).andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].personneId").value(1));
        mvc.perform(get("/api/v1/consultations/2/10/").header("Authorization", client.bearer())).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/consultations/2/999/").header("Authorization", client.bearer())).andExpect(status().isForbidden());
        verify(fixtures.consultations, never()).findById(any());
        mvc.perform(put("/api/v1/personnes/2/").header("Authorization", client.bearer())
                .contentType(APPLICATION_JSON).content("{\"pseudo\":\"Usurpation\",\"adresseMail\":\"other@example.com\",\"imgId\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void recipeAndChildrenCannotBeWrittenByAnotherAccountOrByForgingTheAuthor() throws Exception {
        var client = login("one@example.com");
        mvc.perform(patch("/api/v1/recettes/20/").header("Authorization", client.bearer())
                .contentType(APPLICATION_JSON).content("{\"titre\":\"Intrusion\",\"auteurId\":1}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/ingredients/30/").header("Authorization", client.bearer())
                .contentType(APPLICATION_JSON).content("{\"texte\":\"Intrusion\",\"recetteId\":10}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/recettes/").header("Authorization", client.bearer())
                .contentType(APPLICATION_JSON).content("""
                 {"titre":"Ma recette","categorie":"PLAT","etat":"PUBLIC","portions":2,"imgId":1}
                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.auteurId").value(1));
        verify(fixtures.recettes).save(argThat(recette -> recette.getAuteur().getId().equals(1L)));
        verify(fixtures.ingredients, never()).save(any());
    }

    @Test
    void privateImagesStayHiddenAndCannotBeChosenForPublicRegistration() throws Exception {
        mvc.perform(get("/api/v1/images/")).andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").value(1));
        mvc.perform(get("/api/v1/images/2/")).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/personnes/")
                .contentType(APPLICATION_JSON).content("""
                {"pseudo":"Nouveau","adresseMail":"new@example.com","motDePasse":"MotDePasse123!","imgId":2}
                """))
                .andExpect(status().isNotFound());
        var client = login("one@example.com");
        mvc.perform(get("/api/v1/images/2/").header("Authorization", client.bearer())).andExpect(status().isNotFound());
    }

    @Test
    void logoutRevokesRefreshButAnIssuedAccessJwtLivesUntilExpiration() throws Exception {
        var client = login("one@example.com");
        mvc.perform(post("/api/v1/auth/logout/").cookie(client.refresh()).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isNoContent()).andExpect(cookie().maxAge(AuthController.REFRESH_COOKIE, 0));
        mvc.perform(post("/api/v1/auth/refresh/").cookie(client.refresh()).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me/").header("Authorization", client.bearer())).andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/me/")).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRotatesBothValuesAndReplayBlocksItsSuccessor() throws Exception {
        var client = login("one@example.com");
        var result = mvc.perform(post("/api/v1/auth/refresh/").cookie(client.refresh())
                .header("Authorization", "Bearer expired-token-ignored-on-refresh")
                .contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.refreshToken").doesNotExist()).andReturn();
        var next = result.getResponse().getCookie(AuthController.REFRESH_COOKIE);
        String nextAccess = json.readTree(result.getResponse().getContentAsString()).path("accessToken").asString();
        assertNotEquals(client.refresh().getValue(), next.getValue());
        assertNotEquals(client.access(), nextAccess);
        mvc.perform(get("/api/v1/auth/me/").header("Authorization", "Bearer " + nextAccess)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/refresh/").cookie(client.refresh()).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized()).andExpect(cookie().maxAge(AuthController.REFRESH_COOKIE, 0));
        mvc.perform(post("/api/v1/auth/refresh/").cookie(next).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingRefreshFailsAndLogoutIsIdempotentWithoutBearer() throws Exception {
        mvc.perform(post("/api/v1/auth/refresh/").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized()).andExpect(cookie().maxAge(AuthController.REFRESH_COOKIE, 0));
        mvc.perform(post("/api/v1/auth/logout/").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void httpsMakesRefreshCookieSecure() throws Exception {
        mvc.perform(post("/api/v1/auth/login/").secure(true).contentType(APPLICATION_JSON)
                .content("{\"adresseMail\":\"one@example.com\",\"motDePasse\":\"MotDePasse123!\"}"))
                .andExpect(status().isOk()).andExpect(cookie().secure(AuthController.REFRESH_COOKIE, true));
    }

    @Test
    void technicalFailuresInFilterOrRefreshRemainMasked500NotFalse401() throws Exception {
        var client = login("one@example.com");
        when(fixtures.personnes.findById(1L)).thenThrow(new org.springframework.dao.DataAccessResourceFailureException("SECRET JDBC"));
        mvc.perform(get("/api/v1/auth/me/").header("Authorization", client.bearer()))
                .andExpect(status().isInternalServerError()).andExpect(jsonPath("$.detail").value(ApiProblemResponses.INTERNAL_ERROR))
                .andExpect(content().string(not(containsString("SECRET"))));
        when(fixtures.refreshTokens.findPersonneIdByTokenHash(anyString()))
                .thenThrow(new org.springframework.dao.DataAccessResourceFailureException("SECRET DATABASE"));
        mvc.perform(post("/api/v1/auth/refresh/").cookie(client.refresh()).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isInternalServerError()).andExpect(jsonPath("$.detail").value(ApiProblemResponses.INTERNAL_ERROR))
                    .andExpect(content().string(not(containsString("SECRET"))));
    }

    @Test
    void nonBearerHeadersDoNotDenyPublicRoutesOrAuthenticatePrivateOnes() throws Exception {
        for (String header : List.of("Basic dGVzdDp0ZXN0", "Digest obsolete", "Unknown credentials")) {
            mvc.perform(get("/api/v1/personnes/1/").header("Authorization", header))
                    .andExpect(status().isOk());
            mvc.perform(get("/api/v1/auth/me/").header("Authorization", header))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void documentationIsPublicForGetAndHeadEvenWithCachedBasicCredentials() throws Exception {
        for (String path : List.of("/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/swagger-config",
                "/swagger-ui/index.html", "/swagger-ui/swagger-initializer.js")) {
            mvc.perform(get(path).header("Authorization", "Basic dGVzdDp0ZXN0")).andExpect(status().isOk());
            mvc.perform(head(path).header("Authorization", "Basic dGVzdDp0ZXN0")).andExpect(status().isOk());
        }
        mvc.perform(get("/swagger-ui.html").header("Authorization", "Basic dGVzdDp0ZXN0"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void invalidOrEmptyBearerStillFailsOnPublicDocumentation() throws Exception {
        for (String header : List.of("Bearer", "Bearer ", "Bearer invalid-token", "bearer invalid-token")) {
            mvc.perform(get("/v3/api-docs").header("Authorization", header)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void archivedAccountLosesAccessAndRefreshAndOldHttpSessionsDoNotAuthenticate() throws Exception {
        var client = login("one@example.com");
        fixtures.accounts.get(1L).setArchive(true);
        mvc.perform(get("/api/v1/auth/me/").header("Authorization", client.bearer())).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh/").cookie(client.refresh()).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        var session = new org.springframework.mock.web.MockHttpSession();
        var context = org.springframework.security.core.context.SecurityContextHolder.createEmptyContext();
        context.setAuthentication(org.springframework.security.authentication.UsernamePasswordAuthenticationToken.authenticated(
                new PersonnePrincipal(fixtures.accounts.get(2L)), null, List.of()));
        session.setAttribute("SPRING_SECURITY_CONTEXT", context);
        mvc.perform(get("/api/v1/auth/me/").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void aDeletedAccountCannotKeepUsingItsOldJwt() throws Exception {
        var client = login("one@example.com");
        fixtures.accounts.remove(1L);
        mvc.perform(post("/api/v1/tags/").header("Authorization", client.bearer())
                .contentType(APPLICATION_JSON).content("{\"nom\":\"Interdit\"}"))
                .andExpect(status().isUnauthorized());
        verify(fixtures.tags, never()).save(any());
    }

    @Test
    void tagNamesAreReusedAndGlobalUpdatesDoNotExist() throws Exception {
        var client = login("one@example.com");
        for (int expected : List.of(201, 200)) {
            mvc.perform(post("/api/v1/tags/").header("Authorization", client.bearer())
                    .contentType(APPLICATION_JSON).content("{\"nom\":\"Facile\"}"))
                    .andExpect(status().is(expected)).andExpect(jsonPath("$.id").value(1));
        }
        mvc.perform(patch("/api/v1/tags/1/").header("Authorization", client.bearer())
                .contentType(APPLICATION_JSON).content("{\"nom\":\"Autre\"}"))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(delete("/api/v1/tags/1/").header("Authorization", client.bearer()))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void documentationDescribesBearerRefreshAndPrivateAccountWithoutLeakingMailInPublicProfiles() throws Exception {
        var document = json.readTree(mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        var paths = document.path("paths");
        assertTrue(paths.path("/api/v1/auth/login/").path("post").path("responses").has("200"));
        assertFalse(paths.path("/api/v1/auth/login/").path("post").path("responses").has("201"));
        assertTrue(paths.path("/api/v1/auth/logout/").path("post").path("responses").has("204"));
        assertTrue(paths.path("/api/v1/auth/me/").path("get").path("security").toString().contains("bearerAuth"));
        assertTrue(paths.has("/api/v1/auth/refresh/"));
        assertTrue(paths.path("/api/v1/auth/refresh/").path("post").path("requestBody").path("content").has("application/json"));
        assertTrue(paths.path("/api/v1/auth/logout/").path("post").path("requestBody").path("content").has("application/json"));
        assertFalse(paths.has("/api/v1/auth/csrf/"));
        assertFalse(document.path("components").path("schemas").path("PersonneLectureDto").path("properties").has("adresseMail"));
        assertTrue(document.path("components").path("schemas").path("PersonneCompteDto").path("properties").has("adresseMail"));
        assertFalse(document.path("components").path("securitySchemes").has("session"));
        mvc.perform(get("/swagger-ui/swagger-initializer.js")).andExpect(status().isOk());
    }

    static class Fixtures {
        final PersonneRepository personnes = mock(PersonneRepository.class);
        final RecetteRepository recettes = mock(RecetteRepository.class);
        final ImgRepository images = mock(ImgRepository.class);
        final ConsultationRepository consultations = mock(ConsultationRepository.class);
        final IngredientRepository ingredients = mock(IngredientRepository.class);
        final TagRepository tags = mock(TagRepository.class);
        final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);
        final Map<Long, Personne> accounts = new LinkedHashMap<>();
        final Map<Long, Recette> recipes = new LinkedHashMap<>();
        final Map<Long, Img> pictures = new LinkedHashMap<>();
        final Map<CompositeId2Long, Consultation> views = new LinkedHashMap<>();
        final Map<Long, Ingredient> children = new LinkedHashMap<>();
        final Map<String, Tag> tagNames = new LinkedHashMap<>();
        final Map<String, RefreshToken> tokens = new LinkedHashMap<>();

        void reset(PasswordEncoder passwords) {
            org.mockito.Mockito.reset(personnes, recettes, images, consultations, ingredients, tags, refreshTokens);
            accounts.clear(); recipes.clear(); pictures.clear(); views.clear(); children.clear(); tagNames.clear(); tokens.clear();
            for (long id : List.of(1L, 2L)) {
                var p = new Personne(); p.setId(id); p.setPseudo(id == 1 ? "one" : "two");
                p.setAdresseMail(p.getPseudo() + "@example.com"); p.setMotDePasse(passwords.encode("MotDePasse123!"));
                accounts.put(id, p);
                var r = new Recette(); r.setId(id * 10); r.setTitre("Soupe"); r.setAuteur(p);
                r.setCategorie(Categorie.PLAT); r.setEtat(cdad.projet.recettecuisine.persistance.enums.EtatRecette.PUBLIC);
                r.setPortions(2); recipes.put(r.getId(), r);
                var view = new Consultation(); view.getId().setCle1(id); view.getId().setCle2(10L);
                view.setPersonne(p); view.setRecette(recipes.get(10L)); views.put(view.getId(), view);
            }
            var image = new Img(); image.setId(1L); image.setRole(RoleImage.STANDARD); pictures.put(1L, image);
            accounts.values().forEach(p -> p.setImg(image)); recipes.values().forEach(r -> r.setImg(image));
            var personal = new Img(); personal.setId(2L); personal.setRole(RoleImage.PERSONNELLE);
            personal.setProprietaire(accounts.get(2L)); pictures.put(2L, personal);
            var ingredient = new Ingredient(); ingredient.setId(30L); ingredient.setRecette(recipes.get(20L));
            ingredient.setTexte("Farine"); children.put(30L, ingredient);
            when(personnes.findById(anyLong())).thenAnswer(i -> Optional.ofNullable(accounts.get(i.getArgument(0))));
            when(personnes.findForTokenUpdate(anyLong())).thenAnswer(i -> Optional.ofNullable(accounts.get(i.getArgument(0))));
            when(personnes.getReferenceById(anyLong())).thenAnswer(i -> accounts.get(i.getArgument(0)));
            when(personnes.findByAdresseMail(anyString())).thenAnswer(i -> accounts.values().stream()
                    .filter(p -> p.getAdresseMail().equals(i.getArgument(0))).findFirst());
            when(personnes.existsByAdresseMail(anyString())).thenAnswer(i -> accounts.values().stream()
                    .anyMatch(p -> p.getAdresseMail().equals(i.getArgument(0))));
            when(personnes.existsByAdresseMailAndIdNot(anyString(), anyLong())).thenAnswer(i -> accounts.values().stream()
                    .anyMatch(p -> p.getAdresseMail().equals(i.getArgument(0)) && !p.getId().equals(i.getArgument(1))));
            when(personnes.save(any())).thenAnswer(i -> {
                Personne p = i.getArgument(0); if (p.getId() == null) p.setId(99L); accounts.put(p.getId(), p); return p;
            });
            when(personnes.findAll(any(Pageable.class))).thenAnswer(i -> new PageImpl<>(new ArrayList<>(accounts.values()), i.getArgument(0), accounts.size()));
            when(recettes.findById(anyLong())).thenAnswer(i -> Optional.ofNullable(recipes.get(i.getArgument(0))));
            when(recettes.save(any())).thenAnswer(i -> i.getArgument(0));
            when(ingredients.findById(anyLong())).thenAnswer(i -> Optional.ofNullable(children.get(i.getArgument(0))));
            when(ingredients.save(any())).thenAnswer(i -> i.getArgument(0));
            when(images.findById(anyLong())).thenAnswer(i -> Optional.ofNullable(pictures.get(i.getArgument(0))));
            when(images.save(any())).thenAnswer(i -> { Img img = i.getArgument(0); img.setId(3L); pictures.put(3L, img); return img; });
            when(images.findVisible(nullable(Long.class), any(Pageable.class))).thenAnswer(i -> {
                var visible = pictures.values().stream().filter(p -> p.isPublicAccessible()
                        || (p.getProprietaire() != null && Objects.equals(p.getProprietaire().getId(), i.getArgument(0)))).toList();
                return new PageImpl<>(visible, i.getArgument(1), visible.size());
            });
            when(consultations.findById(any())).thenAnswer(i -> Optional.ofNullable(views.get(i.getArgument(0))));
            when(consultations.findAllByPersonne_Id(anyLong(), any(Pageable.class))).thenAnswer(i -> {
                var own = views.values().stream().filter(v -> v.getPersonne().getId().equals(i.getArgument(0))).toList();
                return new PageImpl<>(own, i.getArgument(1), own.size());
            });
            when(tags.findByNom(anyString())).thenAnswer(i -> Optional.ofNullable(tagNames.get(i.getArgument(0))));
            when(tags.save(any())).thenAnswer(i -> { Tag tag = i.getArgument(0); tag.setId(1L); tagNames.put(tag.getNom(), tag); return tag; });
            when(refreshTokens.save(any())).thenAnswer(i -> { RefreshToken token = i.getArgument(0); tokens.put(token.getTokenHash(), token); return token; });
            when(refreshTokens.findPersonneIdByTokenHash(anyString())).thenAnswer(i -> Optional.ofNullable(tokens.get(i.getArgument(0))).map(t -> t.getPersonne().getId()));
            when(refreshTokens.findByTokenHash(anyString())).thenAnswer(i -> Optional.ofNullable(tokens.get(i.getArgument(0))));
            doAnswer(i -> { tokens.values().stream().filter(t -> t.getFamily().equals(i.getArgument(0))).forEach(t -> t.setRevoked(true)); return null; })
                    .when(refreshTokens).revokeAllByFamily(anyString());
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = {DataSourceAutoConfiguration.class, HibernateJpaAutoConfiguration.class, LiquibaseAutoConfiguration.class})
    @ComponentScan(basePackageClasses = DtoMapperConfig.class,
            excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JpaEntityReferences.class))
    @Import({ApiSecurityConfig.class, PersonneUserDetailsService.class, CurrentPersonne.class, ResourcePermissions.class,
            AuthController.class, PersonneController.class, RecetteController.class, ConsultationController.class,
            ImgController.class, IngredientController.class, TagController.class, GlobalExceptionHandler.class,
            PatchSupport.class, OpenApiConfiguration.class, JwtOpenApiConfiguration.class, AccessTokenServiceImpl.class, AuthServiceImpl.class, RefreshTokenServiceImpl.class,
            PersonneServiceImpl.class, RecetteServiceImpl.class, cdad.projet.recettecuisine.service.recette.RecetteContenuUpdater.class,
            ConsultationServiceImpl.class, ImgServiceImpl.class,
            IngredientServiceImpl.class, TagServiceImpl.class, InscriptionServiceImpl.class})
    static class Config {
        // Ce contexte simule les repositories : la politique de publication réelle a ses tests MVC/H2 dédiés.
        @Bean cdad.projet.recettecuisine.service.recette.RecettePublication publication() {
            return mock(cdad.projet.recettecuisine.service.recette.RecettePublication.class);
        }
        @Bean cdad.projet.recettecuisine.service.img.LocalImageStorage storage() {
            var storage = mock(cdad.projet.recettecuisine.service.img.LocalImageStorage.class);
            when(storage.saveDefault()).thenReturn(new cdad.projet.recettecuisine.service.img.LocalImageStorage.StoredImage(
                    "00000000-0000-0000-0000-000000000001.png", TypeImage.PNG, 128, 128));
            return storage;
        }
        @Bean Fixtures fixtures() { return new Fixtures(); }
        @Bean PersonneRepository personnes(Fixtures f) { return f.personnes; }
        @Bean RecetteRepository recettes(Fixtures f) { return f.recettes; }
        @Bean EtapeRepository etapes() { return mock(EtapeRepository.class); }
        @Bean UstensileRepository ustensiles() { return mock(UstensileRepository.class); }
        @Bean ImgRepository images(Fixtures f) { return f.images; }
        @Bean ConsultationRepository consultations(Fixtures f) { return f.consultations; }
        @Bean IngredientRepository ingredients(Fixtures f) { return f.ingredients; }
        @Bean TagRepository tags(Fixtures f) { return f.tags; }
        @Bean RefreshTokenRepository refreshTokens(Fixtures f) { return f.refreshTokens; }
        @Bean EntityReferences references(Fixtures f) {
            return new EntityReferences() {
                @Override public <T> T reference(Class<T> type, Long id) {
                    if (id == null) return null;
                    Object entity = type == Personne.class ? f.accounts.get(id)
                            : type == Img.class ? f.pictures.get(id) : type == Recette.class ? f.recipes.get(id) : null;
                    if (entity == null) throw new NotFoundException("Référence introuvable.");
                    return type.cast(entity);
                }
            };
        }
    }
}
