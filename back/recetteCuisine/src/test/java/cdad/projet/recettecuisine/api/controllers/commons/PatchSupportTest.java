package cdad.projet.recettecuisine.api.controllers.commons;

import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PatchSupportTest {
    private static ValidatorFactory factory;
    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeAll
    static void validators() { factory = Validation.buildDefaultValidatorFactory(); }

    @AfterAll
    static void close() { factory.close(); }

    private PatchSupport support() { return new PatchSupport(json, factory.getValidator()); }

    @Test
    void absentRequiredPropertiesAreNotValidatedAndExplicitNullIsValidated() {
        assertTrue(support().prepare(json.readTree("{}"), Payload.class).properties().isEmpty());
        var error = assertThrows(ConstraintViolationException.class,
                () -> support().prepare(json.readTree("{\"libelle\":null}"), Payload.class));
        assertEquals("titre", error.getConstraintViolations().iterator().next().getPropertyPath().toString());
    }

    @Test
    void renamedPropertiesAndAliasesUseTheJavaConstraintName() {
        for (String name : new String[]{"libelle", "nom"}) {
            var valid = support().prepare(json.readTree("{\"" + name + "\":\"Soupe\"}"), Payload.class);
            assertEquals(Set.of("titre"), valid.properties());
            assertEquals("Soupe", valid.values().getTitre());
            assertThrows(ConstraintViolationException.class,
                    () -> support().prepare(json.readTree("{\"" + name + "\":\" \"}"), Payload.class));
        }
    }

    @Test
    void readOnlyIgnoredAndUnknownInputsAreNeitherValidatedNorApplied() {
        var patch = support().prepare(json.readTree("""
                {"id":{}, "secret":"nouveau", "inconnu":123}
                """), Payload.class);
        assertTrue(patch.properties().isEmpty());
        var current = new Payload();
        current.setId(7L);
        current.setSecret("ancien");
        support().apply(patch, current);
        assertEquals(7L, current.getId());
        assertEquals("ancien", current.getSecret());
    }

    @Test
    void updateKeepsAbsentValuesButCopiesExplicitNullAndAliases() {
        var current = new Payload();
        current.setTitre("Soupe");
        current.setDescription("À effacer");
        var patch = support().prepare(json.readTree("{\"description\":null}"), Payload.class);
        assertSame(current, support().apply(patch, current));
        assertEquals("Soupe", current.getTitre());
        assertNull(current.getDescription());
        support().apply(support().prepare(json.readTree("{\"nom\":\"Gâteau\"}"), Payload.class), current);
        assertEquals("Gâteau", current.getTitre());
    }

    @Test
    void validationFiltersPayloadViolationsToPresentWritableFields() {
        var validator = mock(Validator.class);
        // La validation complète du payload permet aussi @Valid ; seules les violations des présents sont retenues.
        when(validator.validate(any(Payload.class)))
                .thenAnswer(invocation -> factory.getValidator().validate(invocation.<Payload>getArgument(0)));
        var support = new PatchSupport(json, validator);
        var patch = support.prepare(json.readTree("{\"description\":null,\"id\":42}"), Payload.class);
        support.apply(patch, new Payload());
        assertEquals(Set.of("description"), patch.properties());
        assertNull(patch.values().getId());
        verify(validator).validate(same(patch.values()));
        verifyNoMoreInteractions(validator);
    }

    @Test
    void invalidJsonTypesArePublicBadRequests() {
        for (String body : new String[]{"[]", "null", "42", "{\"description\":{}}"}) {
            assertThrows(BadRequestException.class, () -> support().prepare(json.readTree(body), Payload.class));
        }
    }

    @Getter
    @Setter
    public static class Payload {
        @NotBlank(message = "Le titre est obligatoire.")
        @JsonProperty("libelle")
        @JsonAlias("nom")
        private String titre;

        @Size(max = 20, message = "La description ne doit pas dépasser 20 caractères.")
        private String description;

        @NotNull(message = "L'identifiant est obligatoire.")
        @JsonProperty(access = JsonProperty.Access.READ_ONLY)
        private Long id;

        @NotNull(message = "Le secret est obligatoire.")
        @JsonIgnore
        private String secret;
    }
}
