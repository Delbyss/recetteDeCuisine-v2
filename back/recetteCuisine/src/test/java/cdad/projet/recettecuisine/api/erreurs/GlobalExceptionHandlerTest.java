package cdad.projet.recettecuisine.api.erreurs;

import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;
import cdad.projet.recettecuisine.service.commons.exceptions.ConflictException;
import cdad.projet.recettecuisine.service.commons.exceptions.ForbiddenException;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteEcritureDto;
import cdad.projet.recettecuisine.service.commons.exceptions.ServiceException;
import cdad.projet.recettecuisine.service.commons.exceptions.UnauthorizedException;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Positive;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.server.ResponseStatusException;

import static org.hamcrest.Matchers.*;
import static org.springframework.http.MediaType.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Résolution MVC réelle des exceptions : aucune base, serveur ou service externe. */
class GlobalExceptionHandlerTest {
    private static final String SECRET = "SECRET jdbc:postgresql://private-db mot_de_passe SQL select * from comptes";
    private MockMvc mvc;
    private ValidatorFactory validators;

    @BeforeEach
    void setUp() {
        validators = Validation.buildDefaultValidatorFactory();
        mvc = MockMvcBuilders.standaloneSetup(new ProbeController(validators.getValidator()))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @AfterEach
    void closeValidators() { validators.close(); }

    static Stream<Arguments> businessCases() {
        return Stream.of(Arguments.of("bad", 400), Arguments.of("unauthorized", 401),
                Arguments.of("forbidden", 403), Arguments.of("missing", 404), Arguments.of("conflict", 409));
    }

    @ParameterizedTest
    @MethodSource("businessCases")
    void publishesOnlyTheExplicitBusinessMessage(String kind, int status) throws Exception {
        var response = mvc.perform(get("/errors/" + kind).accept(APPLICATION_JSON))
                .andExpect(status().is(status)).andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                // Spring 7 laisse type absent par défaut : RFC 9457 lui donne alors about:blank.
                .andExpect(jsonPath("$", anyOf(not(hasKey("type")), hasEntry("type", "about:blank"))))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.detail").value("Message métier public."))
                .andExpect(jsonPath("$.instance").value("/errors/" + kind))
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(content().string(not(containsString("SECRET"))));
        response.andExpect(header().doesNotExist("WWW-Authenticate"));
    }

    @Test
    void dtoErrorsExposeInjectedMessagesAndFieldNamesWithoutRejectedValues() throws Exception {
        mvc.perform(post("/validation").contentType(APPLICATION_JSON).content("""
                {"titre":"ab", "categorie":"PLAT", "portions":1001, "auteurId":-3, "imgId":2}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Les données fournies sont invalides."))
                .andExpect(jsonPath("$.errors[*].field", hasItems("titre", "portions", "etat")))
                .andExpect(jsonPath("$.errors[*].message", hasItem("L'état de la recette est obligatoire.")))
                .andExpect(jsonPath("$.errors[?(@.field == 'titre')].message", hasItem(containsString("3"))))
                .andExpect(jsonPath("$.errors[*].rejectedValue").doesNotExist());
    }

    @Test
    void malformedJsonAndWrongEnumStayClientErrorsWithoutParserInternals() throws Exception {
        for (String body : new String[]{"{", "{\"categorie\":\"SECRET\"}", "{\"portions\":\"SECRET\"}"}) {
            mvc.perform(post("/validation").contentType(APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.detail", containsString("JSON")))
                    .andExpect(jsonPath("$.errors").doesNotExist())
                    .andExpect(content().string(not(containsString("SECRET"))))
                    .andExpect(content().string(not(containsString("Exception"))));
        }
    }

    @Test
    void explicitJakartaValidationUsesTheSameSortedFieldErrors() throws Exception {
        mvc.perform(get("/jakarta"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Les données fournies sont invalides."))
                .andExpect(jsonPath("$.errors", hasSize(2)))
                .andExpect(jsonPath("$.errors[0].field").value("alpha"))
                .andExpect(jsonPath("$.errors[1].field").value("zeta"))
                .andExpect(jsonPath("$.errors[*].message", everyItem(is("Le nombre doit être positif."))))
                .andExpect(jsonPath("$.errors[*].rejectedValue").doesNotExist());
    }

    @Test
    void queryAndPathErrorsNameTheParameterWithoutEchoingItsValue() throws Exception {
        mvc.perform(get("/parameter").param("count", "SECRET"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("count"))
                .andExpect(content().string(not(containsString("SECRET"))));
        mvc.perform(get("/parameter"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].message").value("Ce paramètre est obligatoire."));
        mvc.perform(get("/constraint").param("count", "-1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].message").value("Le nombre doit être positif."));
    }

    @Test
    void technicalAndFrameworkServerFailuresNeverPublishDetails() throws Exception {
        for (String kind : new String[]{"service", "sql", "unexpected", "illegal-argument", "framework", "framework-body", "serialization"}) {
            mvc.perform(get("/errors/" + kind)).andExpect(status().isInternalServerError())
                    .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(500))
                    .andExpect(jsonPath("$.detail").value(ApiProblemResponses.INTERNAL_ERROR))
                    .andExpect(content().string(not(containsString("SECRET"))))
                    .andExpect(content().string(not(containsString("Exception"))))
                    .andExpect(jsonPath("$.errors").doesNotExist())
                    .andExpect(jsonPath("$.secret").doesNotExist())
                    .andExpect(jsonPath("$.trace").doesNotExist());
        }
        for (String path : new String[]{"/invalid-result", "/jakarta-invalid-result"}) {
            mvc.perform(get(path)).andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.detail").value(ApiProblemResponses.INTERNAL_ERROR))
                    .andExpect(jsonPath("$.errors").doesNotExist())
                    .andExpect(content().string(not(containsString("SECRET"))));
        }
    }

    @Test
    void standardMvcStatusesAndHeadersArePreserved() throws Exception {
        mvc.perform(get("/unknown")).andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
        mvc.perform(put("/parameter")).andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("GET")));
        mvc.perform(post("/validation").contentType(TEXT_PLAIN).content("text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(header().string("Accept", containsString("application/json")));
        mvc.perform(get("/json-only").accept(TEXT_PLAIN))
                .andExpect(status().isNotAcceptable())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/errors/spring-bad"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("Message métier public."));
        mvc.perform(get("/errors/spring-unauthorized"))
                .andExpect(status().isUnauthorized()).andExpect(header().doesNotExist("WWW-Authenticate"));
        mvc.perform(get("/errors/spring-unauthorized-default"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.detail").value(ApiProblemResponses.UNAUTHENTICATED));
        mvc.perform(get("/errors/spring-headers"))
                .andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "60"));
    }

    @Test
    void securityExceptionsRaisedInsideMvcHaveTheRightStatus() throws Exception {
        mvc.perform(get("/errors/authentication")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(ApiProblemResponses.UNAUTHENTICATED))
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(content().string(not(containsString("SECRET"))));
        mvc.perform(get("/errors/access")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(ApiProblemResponses.ACCESS_DENIED))
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(content().string(not(containsString("SECRET"))));
    }

    @Test
    void onlyNamedBusinessUniquenessConstraintsBecomeConflicts() {
        var handler = new GlobalExceptionHandler();
        for (String name : java.util.List.of("uk_personnes_adresse_mail", "uk_tags_nom", "avis_pkey",
                "consultations_pkey", "recette_tags_pkey", "uk_etapes_recette_ordre")) {
            var cause = new org.hibernate.exception.ConstraintViolationException("SECRET SQL",
                    new java.sql.SQLException("SECRET JDBC"), name);
            var response = handler.integrity(new DataIntegrityViolationException("SECRET", cause));
            org.junit.jupiter.api.Assertions.assertEquals(409, response.getStatusCode().value());
            org.junit.jupiter.api.Assertions.assertEquals(KnownConflict.fromConstraint(name).orElseThrow().clientMessage(), response.getBody().getDetail());
            org.junit.jupiter.api.Assertions.assertFalse(response.getBody().getDetail().contains("SECRET"));
        }
    }

    @Test
    void unknownOrMissingConstraintNamesAndForeignKeysRemainTechnical() {
        var handler = new GlobalExceptionHandler();
        for (String name : new String[]{null, "constraint_inconnue", "fk_avis_recette", "fk_recettes_img"}) {
            var cause = new org.hibernate.exception.ConstraintViolationException(SECRET, new java.sql.SQLException(SECRET), name);
            var response = handler.integrity(new DataIntegrityViolationException(SECRET, cause));
            org.junit.jupiter.api.Assertions.assertEquals(500, response.getStatusCode().value());
            org.junit.jupiter.api.Assertions.assertEquals(ApiProblemResponses.INTERNAL_ERROR, response.getBody().getDetail());
        }
    }

    static Stream<Arguments> concurrencyCases() {
        return Stream.of("optimistic-spring", "optimistic-jpa", "optimistic-hibernate", "optimistic-wrapped",
                        "locked-spring", "locked-jpa", "locked-timeout", "locked-wrapped")
                .map(kind -> Arguments.of(kind, kind.startsWith("optimistic")
                        ? "Cette ressource a changé. Actualisez-la avant de réessayer."
                        : "Cette ressource est en cours de modification. Réessayez dans un instant."));
    }

    @ParameterizedTest
    @MethodSource("concurrencyCases")
    void concurrencyFailuresBecome409WithoutPublishingTechnicalDetails(String kind, String message) throws Exception {
        mvc.perform(get("/errors/" + kind)).andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(message))
                .andExpect(content().string(not(containsString("SECRET"))))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }

    @RestController
    static class ProbeController {
        private final Validator validator;

        ProbeController(Validator validator) { this.validator = validator; }

        @GetMapping("/errors/{kind}")
        public void fail(@PathVariable String kind) {
            var cause = new IllegalStateException(SECRET);
            throw switch (kind) {
                case "bad" -> new BadRequestException("Message métier public.", cause);
                case "unauthorized" -> new UnauthorizedException("Message métier public.", cause);
                case "forbidden" -> new ForbiddenException("Message métier public.", cause);
                case "missing" -> new NotFoundException("Message métier public.", cause);
                case "conflict" -> new ConflictException("Message métier public.", cause);
                case "service" -> new ServiceException(SECRET, cause);
                case "sql" -> new DataIntegrityViolationException(SECRET, cause);
                case "optimistic-spring" -> new org.springframework.dao.OptimisticLockingFailureException(SECRET);
                case "optimistic-jpa" -> new jakarta.persistence.OptimisticLockException(SECRET);
                case "optimistic-hibernate" -> new org.hibernate.StaleStateException(SECRET);
                case "optimistic-wrapped" -> new org.springframework.transaction.TransactionSystemException(SECRET,
                        new jakarta.persistence.OptimisticLockException(SECRET));
                case "locked-spring" -> new org.springframework.dao.PessimisticLockingFailureException(SECRET);
                case "locked-jpa" -> new jakarta.persistence.PessimisticLockException(SECRET);
                case "locked-timeout" -> new jakarta.persistence.LockTimeoutException(SECRET);
                case "locked-wrapped" -> new org.springframework.transaction.TransactionSystemException(SECRET,
                        new jakarta.persistence.LockTimeoutException(SECRET));
                case "framework" -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, SECRET, cause);
                case "framework-body" -> frameworkFailure();
                case "illegal-argument" -> new IllegalArgumentException(SECRET, cause);
                case "serialization" -> new HttpMessageNotWritableException(SECRET, cause);
                case "spring-bad" -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message métier public.");
                case "spring-unauthorized" -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Message métier public.");
                case "spring-unauthorized-default" -> new ResponseStatusException(HttpStatus.UNAUTHORIZED);
                case "spring-headers" -> frameworkHeaders();
                case "authentication" -> new BadCredentialsException(SECRET);
                case "access" -> new AccessDeniedException(SECRET);
                default -> cause;
            };
        }

        private static ErrorResponseException frameworkFailure() {
            var body = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, SECRET);
            body.setTitle(SECRET);
            body.setProperty("secret", SECRET);
            return new ErrorResponseException(HttpStatus.INTERNAL_SERVER_ERROR, body, new IllegalStateException(SECRET));
        }

        private static ErrorResponseException frameworkHeaders() {
            var error = new ErrorResponseException(HttpStatus.TOO_MANY_REQUESTS);
            error.getHeaders().set("Retry-After", "60");
            return error;
        }

        @PostMapping("/validation")
        public RecetteEcritureDto validate(@Valid @RequestBody RecetteEcritureDto dto) { return dto; }

        @GetMapping("/parameter")
        public int parameter(@RequestParam int count) { return count; }

        @GetMapping("/constraint")
        public int constraint(@RequestParam @Positive(message = "Le nombre doit être positif.") int count) { return count; }

        @GetMapping("/jakarta")
        public void jakarta() { throw new ConstraintViolationException(validator.validate(new InvalidInput())); }

        @GetMapping("/jakarta-invalid-result")
        @Positive(message = "SECRET")
        public int jakartaInvalidResult() throws NoSuchMethodException {
            throw new ConstraintViolationException(validator.forExecutables().validateReturnValue(this,
                    ProbeController.class.getMethod("jakartaInvalidResult"), -1));
        }

        @GetMapping(value = "/json-only", produces = "application/json")
        public String jsonOnly() { return "ok"; }

        @GetMapping("/invalid-result")
        @Positive(message = "SECRET")
        public int invalidResult() { return -1; }
    }

    static class InvalidInput {
        @Positive(message = "Le nombre doit être positif.") private int zeta = -2;
        @Positive(message = "Le nombre doit être positif.") private int alpha = -1;
    }
}
