package cdad.projet.recettecuisine.auth;

import cdad.projet.recettecuisine.auth.config.ApiSecurityConfig;
import cdad.projet.recettecuisine.auth.identite.PersonneUserDetailsService;

import cdad.projet.recettecuisine.api.erreurs.ApiProblemResponses;
import cdad.projet.recettecuisine.api.erreurs.GlobalExceptionHandler;
import cdad.projet.recettecuisine.auth.access.AccessTokenService;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import org.springframework.test.context.support.TestPropertySourceUtils;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Vraie chaîne de filtres et sécurité de méthode, sans application/BDD externe. */
class ApiSecurityErrorsTest {
    @Test
    void filtersReturnJsonForMissingInvalidCredentialsAndForbiddenActions() throws Exception {
        try (var context = context(false)) {
            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
            mvc.perform(post("/api/v1/personnes/")).andExpect(status().isOk());
            mvc.perform(get("/secured"))
                    .andExpect(status().isUnauthorized()).andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(header().doesNotExist("WWW-Authenticate"));
            mvc.perform(get("/secured").with(httpBasic("reader", "SECRET")))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value(ApiProblemResponses.UNAUTHENTICATED))
                    .andExpect(header().doesNotExist("WWW-Authenticate"))
                    .andExpect(content().string(not(containsString("SECRET"))));
            mvc.perform(get("/secured").with(httpBasic("reader", "password")))
                    .andExpect(status().isUnauthorized()); // Basic est désormais désactivé.
            mvc.perform(get("/secured").with(user("reader").roles("USER")))
                    .andExpect(status().isOk());
            mvc.perform(get("/admin").with(user("reader").roles("USER")))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403))
                    .andExpect(header().doesNotExist("WWW-Authenticate"));
            mvc.perform(post("/secured").with(user("reader").roles("USER")))
                    .andExpect(status().isOk()); // pas de CSRF pour une écriture authentifiée par Bearer.
        }
    }

    @Test
    void mvcAndFiltersShareTheProblemContractWithoutQueryOrExceptionDetails() throws Exception {
        try (var context = context(false)) {
            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
            var filter401 = assertProblem(mvc.perform(get("/secured").param("token", "SECRET")), 401,
                    "/secured", ApiProblemResponses.UNAUTHENTICATED);
            var mvc401 = assertProblem(mvc.perform(get("/mvc/authentication").with(user("reader"))), 401,
                    "/mvc/authentication", ApiProblemResponses.UNAUTHENTICATED);
            var filter403 = assertProblem(mvc.perform(get("/admin").with(user("reader"))), 403,
                    "/admin", ApiProblemResponses.ACCESS_DENIED);
            var mvc403 = assertProblem(mvc.perform(get("/mvc/access").with(user("reader"))), 403,
                    "/mvc/access", ApiProblemResponses.ACCESS_DENIED);
            assertSameProblem(filter401, mvc401);
            assertSameProblem(filter403, mvc403);
        }
    }

    private static ResultActions assertProblem(ResultActions response, int status, String path, String detail) throws Exception {
        response.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                // Absent signifie about:blank ; une autre valeur ou null explicite reste refusé.
                .andExpect(jsonPath("$", anyOf(not(hasKey("type")), hasEntry("type", "about:blank"))))
                .andExpect(jsonPath("$.title").value(status == 401 ? "Unauthorized" : "Forbidden"))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.detail").value(detail))
                .andExpect(jsonPath("$.instance").value(path))
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(content().string(not(containsString("SECRET"))));
        response.andExpect(header().doesNotExist("WWW-Authenticate"));
        return response;
    }

    private static void assertSameProblem(ResultActions filter, ResultActions mvc) throws Exception {
        var json = JsonMapper.builder().build();
        var filterBody = (ObjectNode) json.readTree(filter.andReturn().getResponse().getContentAsByteArray());
        var mvcBody = (ObjectNode) json.readTree(mvc.andReturn().getResponse().getContentAsByteArray());
        // Ces deux champs ont déjà été vérifiés : seul leur contexte/représentation peut différer.
        filterBody.remove("instance");
        mvcBody.remove("instance");
        filterBody.put("type", "about:blank");
        mvcBody.put("type", "about:blank");
        assertEquals(filterBody, mvcBody, "MVC et les filtres doivent garder le même contenu public.");
    }

    @Test
    void devProfileDoesNotBypassAuthentication() throws Exception {
        try (var context = context(true)) {
            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
            mvc.perform(get("/secured")).andExpect(status().isUnauthorized());
            mvc.perform(post("/secured")).andExpect(status().isUnauthorized());
        }
    }

    private AnnotationConfigWebApplicationContext context(boolean dev) {
        var context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        TestPropertySourceUtils.addInlinedPropertiesToEnvironment(context,
                "app.auth.jwt-secret=" + java.util.Base64.getEncoder().encodeToString(new byte[32]));
        if (dev) context.getEnvironment().setActiveProfiles("dev");
        context.register(Config.class);
        context.refresh();
        return context;
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @EnableWebSecurity
    @EnableMethodSecurity
    @Import({ApiSecurityConfig.class, ProbeController.class, GlobalExceptionHandler.class})
    static class Config {
        @Bean AccessTokenService jwt() { return org.mockito.Mockito.mock(AccessTokenService.class); }
        @Bean
        PersonneUserDetailsService users() {
            return new PersonneUserDetailsService(org.mockito.Mockito.mock(cdad.projet.recettecuisine.persistance.repositories.PersonneRepository.class));
        }
    }

    @RestController
    static class ProbeController {
        @PostMapping("/api/v1/personnes/") public String inscription() { return "ok"; }
        @GetMapping("/secured") public String get() { return "ok"; }
        @PostMapping("/secured") public String post() { return "ok"; }
        @GetMapping("/admin") @PreAuthorize("hasRole('ADMIN')") public String admin() { return "ok"; }
        @GetMapping("/mvc/authentication") public void authentication() { throw new BadCredentialsException("SECRET"); }
        @GetMapping("/mvc/access") public void access() { throw new AccessDeniedException("SECRET"); }
    }
}
