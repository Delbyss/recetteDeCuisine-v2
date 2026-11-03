package cdad.projet.recettecuisine.api.erreurs;

import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.api.mappers.commons.JpaEntityReferences;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteEcritureDto;
import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;
import cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper;

import jakarta.validation.Valid;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Vrai mapper MapStruct appelé par MVC ; résolution des références simulée, sans JPA/BDD. */
class MapperErrorHandlingTest {
    static Stream<Arguments> mappingFailures() {
        var cause = new IllegalStateException("SECRET");
        return Stream.of(
                Arguments.of(new BadRequestException("Référence invalide.", cause), 400, "Référence invalide."),
                Arguments.of(new NotFoundException("Référence absente.", cause), 404, "Référence absente."),
                Arguments.of(new IllegalArgumentException("SECRET", cause), 500, ApiProblemResponses.INTERNAL_ERROR),
                Arguments.of(new DataIntegrityViolationException("SECRET", cause), 500, ApiProblemResponses.INTERNAL_ERROR));
    }

    @ParameterizedTest
    @MethodSource("mappingFailures")
    void mapperFailuresReachTheAdviceWithoutBecomingGenericBadRequests(RuntimeException error, int status,
            String detail) throws Exception {
        try (var context = new AnnotationConfigApplicationContext(MapperConfig.class)) {
            var references = new FailingReferences(error);
            var mvc = MockMvcBuilders.standaloneSetup(new MappingController(context.getBean(RecetteMapper.class), references))
                    .setControllerAdvice(new GlobalExceptionHandler()).build();
            mvc.perform(post("/mapping").contentType(APPLICATION_JSON).content("""
                    {"titre":"Soupe", "categorie":"PLAT", "etat":"PUBLIC", "portions":2, "imgId":2}
                    """))
                    .andExpect(status().is(status))
                    .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(status))
                    .andExpect(jsonPath("$.detail").value(detail))
                    .andExpect(jsonPath("$.errors").doesNotExist())
                    .andExpect(content().string(not(containsString("SECRET"))));
            assertTrue(references.called, "Le test doit atteindre le mapper, pas échouer pendant la validation DTO.");
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ComponentScan(basePackageClasses = DtoMapperConfig.class,
            excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JpaEntityReferences.class))
    static class MapperConfig {}

    @RestController
    static class MappingController {
        private final RecetteMapper mapper;
        private final EntityReferences references;

        MappingController(RecetteMapper mapper, EntityReferences references) {
            this.mapper = mapper;
            this.references = references;
        }

        @PostMapping("/mapping")
        public void map(@Valid @RequestBody RecetteEcritureDto dto) { mapper.toEntity(dto, references); }
    }

    static class FailingReferences implements EntityReferences {
        private final RuntimeException error;
        private boolean called;

        FailingReferences(RuntimeException error) { this.error = error; }

        @Override
        public <T> T reference(Class<T> type, Long id) {
            called = true;
            throw error;
        }
    }
}
