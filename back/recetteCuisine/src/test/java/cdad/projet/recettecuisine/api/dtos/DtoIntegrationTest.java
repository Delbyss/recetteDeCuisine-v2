package cdad.projet.recettecuisine.api.dtos;

import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.api.dtos.associations.avis.AvisEcritureDto;
import cdad.projet.recettecuisine.api.mappers.associations.AvisMapper;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.api.dtos.associations.consultation.ConsultationEcritureDto;
import cdad.projet.recettecuisine.api.mappers.associations.ConsultationMapper;
import cdad.projet.recettecuisine.api.dtos.commons.DtoBase;
import cdad.projet.recettecuisine.api.config.openapi.DtoModelResolver;
import cdad.projet.recettecuisine.api.dtos.commons.DtoVersionnage;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.api.dtos.recette.etape.EtapeEcritureDto;
import cdad.projet.recettecuisine.api.mappers.recette.EtapeMapper;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.api.dtos.img.ImgEcritureDto;
import cdad.projet.recettecuisine.api.mappers.ImgMapper;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.api.dtos.recette.ingredient.IngredientEcritureDto;
import cdad.projet.recettecuisine.api.mappers.recette.IngredientMapper;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.api.dtos.personne.PersonneEcritureDto;
import cdad.projet.recettecuisine.api.mappers.PersonneMapper;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteLectureDto;
import cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteModificationDto;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.api.dtos.associations.recettetag.RecetteTagEcritureDto;
import cdad.projet.recettecuisine.api.mappers.associations.RecetteTagMapper;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.api.dtos.recette.tag.TagEcritureDto;
import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import cdad.projet.recettecuisine.api.dtos.recette.ustensile.UstensileEcritureDto;
import cdad.projet.recettecuisine.api.mappers.recette.UstensileMapper;
import cdad.projet.recettecuisine.utils.copiecontraintes.VerificationCopieDemarrage;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.media.Schema;
import jakarta.persistence.EntityManager;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Size;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.hibernate.Hibernate;
import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.engine.jdbc.connections.internal.UserSuppliedConnectionProviderImpl;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

/** Copie des annotations + MapStruct + validation réelle, sans Boot ni accès à PostgreSQL. */
class DtoIntegrationTest {
    private static StandardServiceRegistry registry;
    private static SessionFactory sessionFactory;
    private static AnnotationConfigApplicationContext context;
    private static ValidatorFactory validators;

    @BeforeAll
    static void setUp() {
        registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
                .applySetting("hibernate.boot.allow_jdbc_metadata_access", false)
                .applySetting("hibernate.connection.provider_class", UserSuppliedConnectionProviderImpl.class)
                .applySetting("hibernate.hbm2ddl.auto", "none").build();
        var sources = new MetadataSources(registry);
        for (Class<?> entity : new Class<?>[]{Personne.class, Recette.class, Img.class, Ingredient.class,
                Etape.class, Ustensile.class, Tag.class, RecetteTag.class, Avis.class, Consultation.class}) {
            sources.addAnnotatedClass(entity);
        }
        sessionFactory = sources.buildMetadata().buildSessionFactory();
        validators = Validation.buildDefaultValidatorFactory();
        context = new AnnotationConfigApplicationContext();
        context.registerBean(EntityManager.class, () -> (EntityManager) Proxy.newProxyInstance(
                EntityManager.class.getClassLoader(), new Class<?>[]{EntityManager.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getReference")) {
                        return Hibernate.createDetachedProxy(sessionFactory, (Class<?>) args[0], args[1]);
                    }
                    if (method.getName().equals("toString")) return "No JDBC test EntityManager";
                    if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                    if (method.getName().equals("equals")) return proxy == args[0];
                    if (method.getName().equals("close")) return null;
                    throw new UnsupportedOperationException("Aucun accès SQL autorisé : " + method.getName());
                }));
        // Ce test vérifie le mapping et les proxys ; l'existence des références est testée séparément.
        context.registerBean("mapperTestReferences", EntityReferences.class, () -> new EntityReferences() {
            @Override
            public <T> T reference(Class<T> type, Long id) {
                return id == null ? null : Hibernate.createDetachedProxy(sessionFactory, type, id);
            }
        }, definition -> definition.setPrimary(true));
        context.scan("cdad.projet.recettecuisine.api.mappers");
        context.register(VerificationCopieDemarrage.class);
        context.refresh();
    }

    @AfterAll
    static void tearDown() {
        if (context != null) context.close();
        if (validators != null) validators.close();
        if (sessionFactory != null) sessionFactory.close();
        if (registry != null) StandardServiceRegistryBuilder.destroy(registry);
    }

    static Stream<Class<?>> dtoTypes() {
        return Stream.of(PersonneEcritureDto.class, RecetteEcritureDto.class, ImgEcritureDto.class, IngredientEcritureDto.class,
                EtapeEcritureDto.class, UstensileEcritureDto.class, TagEcritureDto.class, RecetteTagEcritureDto.class, AvisEcritureDto.class, ConsultationEcritureDto.class);
    }

    @ParameterizedTest
    @MethodSource("dtoTypes")
    void explicitDtosHaveCopiedAnnotationsAndNoJpaAnnotations(Class<?> type) {
        assertDoesNotThrow(() -> VerificationCopieDemarrage.verifier(type));
        for (Class<?> current = type; current != Object.class; current = current.getSuperclass()) {
            for (var field : current.getDeclaredFields()) {
                for (var annotation : field.getDeclaredAnnotations()) {
                    assertFalse(annotation.annotationType().getPackageName().startsWith("jakarta.persistence"));
                }
            }
        }
    }

    @ParameterizedTest
    @MethodSource("dtoTypes")
    void eachResourceKeepsIndependentConstraintsAndDocumentsOptionalModification(Class<?> writeType) throws Exception {
        Class<?> patchType = Class.forName(writeType.getName().replace("EcritureDto", "ModificationDto"));
        Class<?> readType = Class.forName(writeType.getName().replace("EcritureDto", "LectureDto"));
        for (Class<?> type : new Class<?>[]{writeType, patchType, readType}) {
            assertTrue(type.getSuperclass() == DtoBase.class || type.getSuperclass() == DtoVersionnage.class,
                    "Seuls les attributs techniques sont hérités : " + type.getName());
            assertDoesNotThrow(() -> VerificationCopieDemarrage.verifier(type));
            assertTrue(type.getDeclaredFields().length > 0, "Attributs déclarés dans le contrat : " + type.getName());
        }
        assertFalse(validators.getValidator().validate(writeType.getConstructor().newInstance()).isEmpty(), writeType.getName());
        var converter = new ModelConverters(false);
        converter.addConverter(new DtoModelResolver(new com.fasterxml.jackson.databind.ObjectMapper(), false));
        var writeSchema = converter.read(writeType).get(writeType.getSimpleName());
        var patchSchema = converter.read(patchType).get(patchType.getSimpleName());
        assertNotNull(writeSchema.getRequired(), writeType.getName());
        assertFalse(writeSchema.getRequired().isEmpty(), writeType.getName());
        assertTrue(patchSchema.getRequired() == null || patchSchema.getRequired().isEmpty(), patchType.getName());
    }

    @ParameterizedTest
    @MethodSource("dtoTypes")
    void inheritedTechnicalAttributesRemainReadOnlyAndCompositeDtosExposeNoArtificialId(Class<?> type) throws Exception {
        var json = JsonMapper.builder().build();
        var dto = (DtoVersionnage) json.readValue("{\"version\":9}", type);
        assertNull(dto.getVersion());
        dto.setVersion(7L);
        assertEquals(7L, json.readTree(json.writeValueAsString(dto)).get("version").asLong());
        if (dto instanceof DtoBase) {
            var simple = (DtoBase) json.readValue("{\"id\":42}", type);
            assertNull(simple.getId());
            simple.setId(5L);
            assertEquals(5L, json.readTree(json.writeValueAsString(simple)).get("id").asLong());
        } else {
            assertNull(json.readTree(json.writeValueAsString(dto)).get("id"));
        }
        var schema = new ModelConverters().read(type).get(type.getSimpleName());
        assertEquals(Boolean.TRUE, ((Schema<?>) schema.getProperties().get("version")).getReadOnly());
        if (dto instanceof DtoBase) assertEquals(Boolean.TRUE, ((Schema<?>) schema.getProperties().get("id")).getReadOnly());
        else assertFalse(schema.getProperties().containsKey("id"));
    }

    @Test
    void realValidatorUsesInjectedMessagesAndBounds() throws Exception {
        var dto = validRecette();
        assertTrue(validators.getValidator().validate(dto).isEmpty());
        dto.setTitre(" ");
        dto.setPortions(1001);
        var violations = validators.getValidator().validate(dto);
        assertEquals(Set.of("titre", "portions"), violations.stream()
                .map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet()));
        assertTrue(violations.stream().anyMatch(v -> v.getMessage().equals("Le titre est obligatoire.")));
        assertTrue(violations.stream().anyMatch(v -> v.getMessage().contains("1000")));
        for (Class<?> type : new Class<?>[]{RecetteEcritureDto.class, RecetteLectureDto.class, RecetteModificationDto.class}) {
            assertEquals(150, type.getDeclaredField("titre").getAnnotation(Size.class).max());
            assertEquals(3, type.getDeclaredField("titre").getAnnotation(Size.class).min());
            assertNotNull(type.getDeclaredField("titre").getAnnotation(jakarta.validation.constraints.NotBlank.class));
        }
        assertNull(RecetteLectureDto.class.getDeclaredField("datePublication")
                .getAnnotation(jakarta.validation.constraints.NotNull.class));
    }

    @Test
    void generatedMapperIgnoresTechnicalInputsAndKeepsRelationsLazy() {
        var dto = new RecetteEcritureDto();
        dto.setTitre("Soupe");
        dto.setCategorie(Categorie.PLAT);
        dto.setEtat(cdad.projet.recettecuisine.persistance.enums.EtatRecette.PUBLIC);
        dto.setPortions(2);
        dto.setImgId(2L);
        dto.setId(42L);
        dto.setVersion(9L);
        var mapper = context.getBean(RecetteMapper.class);
        var entity = mapper.toEntity(dto, context.getBean(EntityReferences.class));
        assertNull(entity.getId());
        assertNull(entity.getVersion());
        assertNull(entity.getDatePublication());
        assertEquals(cdad.projet.recettecuisine.persistance.enums.EtatRecette.PUBLIC, entity.getEtat());
        assertNull(entity.getAuteur());
        var auteur = new Personne();
        auteur.setId(1L);
        entity.setAuteur(auteur); // Attribué par le service, pas par le mapper.
        assertFalse(Hibernate.isInitialized(entity.getImg()));
        var result = mapper.toDto(entity);
        var modification = mapper.toModificationDto(entity);
        assertEquals(1L, result.getAuteurId());
        assertEquals(dto.getImgId(), result.getImgId());
        assertEquals(dto.getTitre(), result.getTitre());
        assertEquals(result.getImgId(), modification.getImgId());
        assertEquals(result.getTitre(), modification.getTitre());
        assertSame(auteur, entity.getAuteur());
        assertFalse(Hibernate.isInitialized(entity.getImg()));
    }

    @Test
    void otherMappersCopyScalarsAndReferencesWithoutInventingAccountCredentials() {
        var references = context.getBean(EntityReferences.class);
        var person = new PersonneEcritureDto();
        person.setPseudo("cuisinier");
        person.setAdresseMail("test@example.com");
        person.setImgId(2L);
        var personMapper = context.getBean(PersonneMapper.class);
        var account = personMapper.toEntity(person, references);
        assertNull(account.getMotDePasse());
        assertEquals(person.getAdresseMail(), personMapper.toCompteDto(account).getAdresseMail());
        assertEquals(2L, personMapper.toDto(account).getImgId());

        var image = new ImgEcritureDto();
        image.setRole(cdad.projet.recettecuisine.persistance.enums.RoleImage.STANDARD);
        var imageMapper = context.getBean(ImgMapper.class);
        var img = imageMapper.toEntity(image, references);
        assertNull(img.getProprietaire());
        assertNull(imageMapper.toDto(img).getProprietaireId());

        var ingredient = new IngredientEcritureDto();
        ingredient.setTexte("300 g de farine");
        ingredient.setRecetteId(12L);
        var ingredientMapper = context.getBean(IngredientMapper.class);
        var ingredientEntity = ingredientMapper.toEntity(ingredient, references);
        assertEquals(ingredient.getTexte(), ingredientMapper.toDto(ingredientEntity).getTexte());
        assertEquals(12L, ingredientMapper.toDto(ingredientEntity).getRecetteId());

        var step = new EtapeEcritureDto();
        step.setOrdre(1);
        step.setTexte("Mélanger");
        step.setRecetteId(12L);
        var stepMapper = context.getBean(EtapeMapper.class);
        var stepEntity = stepMapper.toEntity(step, references);
        assertEquals(1, stepMapper.toDto(stepEntity).getOrdre());
        assertEquals(step.getTexte(), stepMapper.toDto(stepEntity).getTexte());

        var utensil = new UstensileEcritureDto();
        utensil.setTexte("Fouet");
        utensil.setRecetteId(12L);
        var utensilMapper = context.getBean(UstensileMapper.class);
        var utensilEntity = utensilMapper.toEntity(utensil, references);
        assertEquals(utensil.getTexte(), utensilMapper.toDto(utensilEntity).getTexte());
        assertEquals(12L, utensilMapper.toDto(utensilEntity).getRecetteId());
    }

    @Test
    void compositeKeyMappersPreserveBothComponentsWithoutLoadingRelations() {
        var references = context.getBean(EntityReferences.class);
        var tag = new RecetteTagEcritureDto();
        tag.setRecetteId(12L);
        tag.setTagId(34L);
        var tagMapper = context.getBean(RecetteTagMapper.class);
        var link = tagMapper.toEntity(tag, references);
        assertEquals(12L, link.getId().getCle1());
        assertEquals(34L, link.getId().getCle2());
        assertTrue(link.isNew());
        assertFalse(Hibernate.isInitialized(link.getRecette()));
        assertFalse(Hibernate.isInitialized(link.getTag()));
        assertEquals(12L, tagMapper.toDto(link).getRecetteId());
        assertEquals(34L, tagMapper.toDto(link).getTagId());

        var avis = new AvisEcritureDto();
        avis.setPersonneId(56L);
        avis.setRecetteId(12L);
        avis.setEtoiles(4);
        var avisMapper = context.getBean(AvisMapper.class);
        var review = avisMapper.toEntity(avis, references);
        assertEquals(56L, review.getId().getCle1());
        assertEquals(12L, review.getId().getCle2());
        assertEquals(4, avisMapper.toDto(review).getEtoiles());

        var consultation = new ConsultationEcritureDto();
        consultation.setPersonneId(56L);
        consultation.setRecetteId(12L);
        consultation.setFavori(true);
        var consultationMapper = context.getBean(ConsultationMapper.class);
        var view = consultationMapper.toEntity(consultation, references);
        assertEquals(56L, view.getId().getCle1());
        assertEquals(12L, view.getId().getCle2());
        assertNull(view.getDateDerniereVue());
        assertTrue(consultationMapper.toDto(view).getFavori());
    }

    /** Les mappers sont rangés par thème (racine, recette/, associations/), comme les autres couches. */
    private static Class<?> mapperType(String resource) throws ClassNotFoundException {
        for (String sub : new String[] {"", "recette.", "associations."}) {
            try {
                return Class.forName("cdad.projet.recettecuisine.api.mappers." + sub + resource + "Mapper");
            } catch (ClassNotFoundException ignored) {
                // Thème suivant.
            }
        }
        throw new ClassNotFoundException(resource + "Mapper");
    }

    @ParameterizedTest
    @MethodSource("dtoTypes")
    void independentInputContractsKeepTheirMappingAndNullSemantics(Class<?> writeType) throws Exception {
        String resource = writeType.getSimpleName().replace("EcritureDto", "");
        Class<?> mapperType = mapperType(resource);
        Class<?> patchType = Class.forName(writeType.getName().replace("EcritureDto", "ModificationDto"));
        Object mapper = context.getBean(mapperType);
        var references = context.getBean(EntityReferences.class);
        Object write = writeType.getConstructor().newInstance();
        Object patch = patchType.getConstructor().newInstance();
        var writeProperties = new org.springframework.beans.BeanWrapperImpl(write);
        var patchProperties = new org.springframework.beans.BeanWrapperImpl(patch);
        for (var field : writeType.getDeclaredFields()) {
            if (java.util.List.class.isAssignableFrom(field.getType())) continue; // Collections synchronisées par le service.
            writeProperties.setPropertyValue(field.getName(), sampleValue(field.getType(), false));
        }
        for (var field : patchType.getDeclaredFields()) {
            if (java.util.List.class.isAssignableFrom(field.getType())) continue;
            patchProperties.setPropertyValue(field.getName(), sampleValue(field.getType(), true));
        }

        var create = mapperType.getMethod("toEntity", writeType, EntityReferences.class);
        Class<?> entityType = create.getReturnType();
        Object entity = create.invoke(mapper, write, references);
        // Le profil public Personne ne contient volontairement plus l'adresse mail.
        var toDto = mapperType.getMethod(resource.equals("Personne") ? "toCompteDto" : "toDto", entityType);
        var update = mapperType.getMethod("patch", patchType, entityType, EntityReferences.class);
        var json = JsonMapper.builder().build();
        String original = json.writeValueAsString(toDto.invoke(mapper, entity));
        Object current = mapperType.getMethod("toModificationDto", entityType).invoke(mapper, entity);
        // Le contrôleur initialise toujours le DTO avant d'appliquer le JSON PATCH.
        current = json.readerForUpdating(current).readValue(json.readTree("{}"));
        update.invoke(mapper, current, entity, references);
        assertEquals(original, json.writeValueAsString(toDto.invoke(mapper, entity)), resource + " : PATCH vide");

        update.invoke(mapper, patch, entity, references);
        var result = new org.springframework.beans.BeanWrapperImpl(toDto.invoke(mapper, entity));
        boolean composite = writeType.getSuperclass() == DtoVersionnage.class;
        for (var field : patchType.getDeclaredFields()) {
            if (java.util.List.class.isAssignableFrom(field.getType())) continue;
            boolean identity = composite && field.getName().endsWith("Id");
            assertEquals(sampleValue(field.getType(), !identity), result.getPropertyValue(field.getName()),
                    resource + " : PATCH " + field.getName());
        }

        // Le mapper reçoit un état assemblé : ses nulls explicites effacent les facultatifs.
        var assembled = new org.springframework.beans.BeanWrapperImpl(
                mapperType.getMethod("toModificationDto", entityType).invoke(mapper, entity));
        for (var field : patchType.getDeclaredFields()) {
            if (java.util.List.class.isAssignableFrom(field.getType())) continue;
            if (field.getType() != Boolean.class) assembled.setPropertyValue(field.getName(), null);
        }
        update.invoke(mapper, assembled.getWrappedInstance(), entity, references);
        result = new org.springframework.beans.BeanWrapperImpl(toDto.invoke(mapper, entity));
        for (var field : patchType.getDeclaredFields()) {
            if (java.util.List.class.isAssignableFrom(field.getType())) continue;
            Object expected = composite && field.getName().endsWith("Id")
                    ? sampleValue(field.getType(), false) : field.getType() == Boolean.class ? false : null;
            assertEquals(expected, result.getPropertyValue(field.getName()), resource + " : PATCH null assemblé " + field.getName());
        }

        mapperType.getMethod("replace", writeType, entityType, EntityReferences.class)
                .invoke(mapper, writeType.getConstructor().newInstance(), entity, references);
        result = new org.springframework.beans.BeanWrapperImpl(toDto.invoke(mapper, entity));
        for (var field : writeType.getDeclaredFields()) {
            if (java.util.List.class.isAssignableFrom(field.getType())) continue;
            Object expected = composite && field.getName().endsWith("Id")
                    ? sampleValue(field.getType(), false) : field.getType() == Boolean.class ? false : null;
            assertEquals(expected, result.getPropertyValue(field.getName()), resource + " : PUT " + field.getName());
        }
    }

    private static Object sampleValue(Class<?> type, boolean modified) {
        if (type == String.class) return modified ? "Nouvelle valeur" : "Valeur initiale";
        if (type == Long.class) return modified ? 34L : 12L;
        if (type == Integer.class) return modified ? 4 : 3;
        if (type == Boolean.class) return !modified;
        if (type.isEnum()) {
            Object[] values = type.getEnumConstants();
            return values[modified ? values.length - 1 : 0];
        }
        throw new IllegalArgumentException("Type de fixture non pris en charge : " + type);
    }

    @Test
    void jsonAcceptsNoTechnicalDatesAndNeverExposesPasswordHash() throws Exception {
        var json = JsonMapper.builder().build();
        var dto = json.readValue("""
                {"titre":"Soupe", "datePublication":"2026-10-14T12:00:00Z", "id":42, "version":9, "archive":true}
                """, RecetteLectureDto.class);
        assertNull(dto.getDatePublication());
        assertNull(dto.getId());
        assertNull(dto.getVersion());
        assertNull(dto.getEtat());
        dto.setDatePublication(Instant.parse("2026-10-14T12:00:00Z"));
        assertTrue(json.writeValueAsString(dto).contains("2026-10-14T12:00:00Z"));
        var person = new Personne();
        person.setPseudo("test");
        person.setMotDePasse("SECRET_HASH");
        var publicDto = context.getBean(PersonneMapper.class).toDto(person);
        assertThrows(NoSuchMethodException.class, () -> publicDto.getClass().getMethod("getMotDePasse"));
        String output = json.writeValueAsString(publicDto);
        assertFalse(output.contains("SECRET_HASH"));
        assertFalse(output.contains("motDePasse"));
    }

    @Test
    void openApiSchemaSeesInjectedStringSize() {
        var resolver = new io.swagger.v3.core.jackson.ModelResolver(new com.fasterxml.jackson.databind.ObjectMapper());
        var converters = new ModelConverters();
        converters.addConverter(resolver);
        var schema = converters.read(RecetteEcritureDto.class).get("RecetteEcritureDto");
        assertNotNull(schema);
        assertEquals(150, ((Schema<?>) schema.getProperties().get("titre")).getMaxLength());
        assertFalse(schema.getProperties().containsKey("datePublication"));
        var read = converters.read(RecetteLectureDto.class).get("RecetteLectureDto");
        assertEquals(Boolean.TRUE, ((Schema<?>) read.getProperties().get("datePublication")).getReadOnly());
    }

    private static RecetteEcritureDto validRecette() {
        var dto = new RecetteEcritureDto();
        dto.setTitre("Soupe");
        dto.setCategorie(Categorie.PLAT);
        dto.setPortions(2);
        dto.setEtat(cdad.projet.recettecuisine.persistance.enums.EtatRecette.PUBLIC);
        dto.setImgId(2L);
        return dto;
    }
}
