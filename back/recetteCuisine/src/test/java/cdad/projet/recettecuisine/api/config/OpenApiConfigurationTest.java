package cdad.projet.recettecuisine.api.config;

import cdad.projet.recettecuisine.api.config.openapi.GlobalSchema;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteLectureDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteModificationDto;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.media.Schema;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.properties.SpringDocConfigProperties.ApiDocs.OpenApiVersion;
import org.springdoc.core.providers.ObjectMapperProvider;

import static org.junit.jupiter.api.Assertions.*;

/** Vérifie les contraintes réellement copiées dans les DTO, sans accès à une base. */
class OpenApiConfigurationTest {
    private static ValidatorFactory validators;

    @BeforeAll
    static void setUp() {
        validators = Validation.buildDefaultValidatorFactory();
    }

    @AfterAll
    static void tearDown() {
        if (validators != null) validators.close();
    }

    @ParameterizedTest
    @EnumSource(OpenApiVersion.class)
    void documentsNullabilityWithoutChangingRequired(OpenApiVersion version) throws Exception {
        var properties = new SpringDocConfigProperties();
        properties.getApiDocs().setVersion(version);
        var provider = new ObjectMapperProvider(properties);
        var converters = new ModelConverters(provider.isOpenapi31());
        converters.addConverter(new OpenApiConfiguration().dtoModelResolver(provider));

        var write = converters.read(RecetteEcritureDto.class).get("RecetteEcritureDto");
        var patch = converters.read(RecetteModificationDto.class).get("RecetteModificationDto");
        Schema<?> description = (Schema<?>) write.getProperties().get("description");
        Schema<?> title = (Schema<?>) write.getProperties().get("titre");
        Schema<?> patchTitle = (Schema<?>) patch.getProperties().get("titre");

        assertTrue(write.getRequired().contains("titre"));
        assertFalse(write.getRequired().contains("description"));
        assertTrue(patch.getRequired() == null || patch.getRequired().isEmpty());
        assertEquals(5000, description.getMaxLength());
        assertEquals(3, title.getMinLength());

        // Vérifie aussi le JSON publié, pas seulement les objets de schéma en mémoire.
        var descriptionJson = provider.jsonMapper().readTree(provider.jsonMapper().writeValueAsString(description));
        var titleJson = provider.jsonMapper().readTree(provider.jsonMapper().writeValueAsString(title));
        if (provider.isOpenapi31()) {
            assertTrue(description.getTypes().contains("string"));
            assertTrue(description.getTypes().contains("null"));
            assertFalse(title.getTypes().contains("null"));
            assertFalse(patchTitle.getTypes().contains("null"));
            assertTrue(descriptionJson.path("type").isArray());
            assertFalse(descriptionJson.has("nullable"));
        } else {
            assertEquals(Boolean.TRUE, description.getNullable());
            assertNotEquals(Boolean.TRUE, title.getNullable());
            assertNotEquals(Boolean.TRUE, patchTitle.getNullable());
            assertEquals("string", descriptionJson.path("type").asText());
            assertTrue(descriptionJson.path("nullable").asBoolean());
            assertFalse(titleJson.path("nullable").asBoolean());
        }
        var read = converters.read(RecetteLectureDto.class).get("RecetteLectureDto");
        Schema<?> readTitle = (Schema<?>) read.getProperties().get("titre");
        assertFalse(provider.isOpenapi31() ? readTitle.getTypes().contains("null")
                : Boolean.TRUE.equals(readTitle.getNullable()));
    }

    @ParameterizedTest
    @EnumSource(OpenApiVersion.class)
    void globalRequiredModeIsOnlyADefaultAndDoesNotChangeNullability(OpenApiVersion version) {
        var properties = new SpringDocConfigProperties();
        properties.getApiDocs().setVersion(version);
        var provider = new ObjectMapperProvider(properties);
        var converters = new ModelConverters(provider.isOpenapi31());
        converters.addConverter(new OpenApiConfiguration().dtoModelResolver(provider));

        var optional = converters.read(OptionalPropertiesDto.class).get("OptionalPropertiesDto");
        assertEquals(java.util.List.of("exception"), optional.getRequired());
        Schema<?> title = (Schema<?>) optional.getProperties().get("title");
        assertFalse(provider.isOpenapi31() ? title.getTypes().contains("null")
                : Boolean.TRUE.equals(title.getNullable()));
        Schema<?> exception = (Schema<?>) optional.getProperties().get("exception");
        assertTrue(provider.isOpenapi31() ? exception.getTypes().contains("null")
                : Boolean.TRUE.equals(exception.getNullable()));

        var required = converters.read(RequiredPropertiesDto.class).get("RequiredPropertiesDto");
        assertEquals(java.util.List.of("inherited", "renamed"), required.getRequired());
        assertEquals("Description conservée", ((Schema<?>) required.getProperties().get("renamed")).getDescription());
        var automatic = converters.read(AutomaticPropertiesDto.class).get("AutomaticPropertiesDto");
        assertEquals(java.util.List.of("title"), automatic.getRequired());
    }

    @GlobalSchema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.NOT_REQUIRED)
    public static class OptionalPropertiesDto extends ParentDto {
        @NotBlank(message = "Le titre est obligatoire.")
        public String title;

        @io.swagger.v3.oas.annotations.media.Schema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED)
        public String exception;
    }

    @GlobalSchema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED)
    public static class RequiredPropertiesDto extends ParentDto {
        @com.fasterxml.jackson.annotation.JsonProperty("renamed")
        @io.swagger.v3.oas.annotations.media.Schema(description = "Description conservée")
        public String name;

        @NotNull(message = "La valeur est obligatoire.")
        @io.swagger.v3.oas.annotations.media.Schema(requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.NOT_REQUIRED)
        public String exception;
    }

    @GlobalSchema
    public static class AutomaticPropertiesDto {
        @NotNull(message = "Le titre est obligatoire.")
        public String title;
        public String description;
    }

    @ParameterizedTest
    @EnumSource(OpenApiVersion.class)
    void readsNestedConstraintAnnotationsAndInheritedGetters(OpenApiVersion version) {
        var properties = new SpringDocConfigProperties();
        properties.getApiDocs().setVersion(version);
        var provider = new ObjectMapperProvider(properties);
        var converters = new ModelConverters(provider.isOpenapi31());
        converters.addConverter(new OpenApiConfiguration().dtoModelResolver(provider));
        var schema = converters.read(ComposedDto.class).get("ComposedDto");
        for (String name : new String[]{"nested", "blank", "empty", "inherited", "primitive"}) {
            Schema<?> property = (Schema<?>) schema.getProperties().get(name);
            assertNotNull(property, name);
            assertFalse(provider.isOpenapi31() ? property.getTypes().contains("null")
                    : Boolean.TRUE.equals(property.getNullable()), name);
        }
        for (String name : new String[]{"optional", "explicit"}) {
            Schema<?> property = (Schema<?>) schema.getProperties().get(name);
            assertTrue(provider.isOpenapi31() ? property.getTypes().contains("null")
                    : Boolean.TRUE.equals(property.getNullable()), name);
        }

        // Confirme que Bean Validation voit bien le NotNull imbriqué deux fois.
        assertTrue(validators.getValidator().validate(new ComposedDto()).stream()
                .anyMatch(violation -> violation.getPropertyPath().toString().equals("nested")));
    }

    public static class ParentDto {
        @NotNull(message = "La propriété héritée est obligatoire.")
        public String getInherited() { return null; }
    }

    public static class ComposedDto extends ParentDto {
        @NestedRequired
        public String nested;

        @RequiredText
        public String blank;

        @RequiredContent
        public String empty;

        @Size(max = 50, message = "Maximum 50 caractères.")
        public String optional;

        public int primitive;

        @NestedRequired
        @io.swagger.v3.oas.annotations.media.Schema(nullable = true)
        public String explicit;
    }

    @NotNull(message = "La valeur est obligatoire.")
    @Constraint(validatedBy = {})
    @Target({ElementType.FIELD, ElementType.ANNOTATION_TYPE})
    @Retention(RetentionPolicy.RUNTIME)
    public @interface Required {
        String message() default "La valeur est obligatoire.";
        Class<?>[] groups() default {};
        Class<? extends Payload>[] payload() default {};
    }

    @Required
    @Constraint(validatedBy = {})
    @Target(ElementType.FIELD)
    @Retention(RetentionPolicy.RUNTIME)
    public @interface NestedRequired {
        String message() default "La valeur imbriquée est obligatoire.";
        Class<?>[] groups() default {};
        Class<? extends Payload>[] payload() default {};
    }

    @NotBlank(message = "Le texte est obligatoire.")
    @Constraint(validatedBy = {})
    @Target(ElementType.FIELD)
    @Retention(RetentionPolicy.RUNTIME)
    public @interface RequiredText {
        String message() default "Le texte est obligatoire.";
        Class<?>[] groups() default {};
        Class<? extends Payload>[] payload() default {};
    }

    @NotEmpty(message = "Le contenu est obligatoire.")
    @Constraint(validatedBy = {})
    @Target(ElementType.FIELD)
    @Retention(RetentionPolicy.RUNTIME)
    public @interface RequiredContent {
        String message() default "Le contenu est obligatoire.";
        Class<?>[] groups() default {};
        Class<? extends Payload>[] payload() default {};
    }
}
