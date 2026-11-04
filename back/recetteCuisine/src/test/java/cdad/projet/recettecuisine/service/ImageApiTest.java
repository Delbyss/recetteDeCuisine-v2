package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.auth.config.ApiSecurityConfig;
import cdad.projet.recettecuisine.api.controllers.associations.AvisController;
import cdad.projet.recettecuisine.service.associations.AvisServiceImpl;
import cdad.projet.recettecuisine.api.controllers.associations.ConsultationController;
import cdad.projet.recettecuisine.service.associations.ConsultationServiceImpl;
import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;
import cdad.projet.recettecuisine.api.controllers.recette.EtapeController;
import cdad.projet.recettecuisine.service.recette.EtapeServiceImpl;
import cdad.projet.recettecuisine.api.erreurs.GlobalExceptionHandler;
import cdad.projet.recettecuisine.service.img.ImageSanitizer;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.api.controllers.ImgController;
import cdad.projet.recettecuisine.persistance.repositories.ImgRepository;
import cdad.projet.recettecuisine.service.img.ImgService;
import cdad.projet.recettecuisine.service.img.ImgServiceImpl;
import cdad.projet.recettecuisine.api.controllers.recette.IngredientController;
import cdad.projet.recettecuisine.service.recette.IngredientServiceImpl;
import cdad.projet.recettecuisine.api.config.JwtOpenApiConfiguration;
import cdad.projet.recettecuisine.auth.access.AccessTokenService;
import cdad.projet.recettecuisine.auth.access.AccessTokenServiceImpl;
import cdad.projet.recettecuisine.service.img.LocalImageStorage;
import cdad.projet.recettecuisine.api.config.OpenApiConfiguration;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.api.controllers.PersonneController;
import cdad.projet.recettecuisine.auth.identite.PersonnePrincipal;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;
import cdad.projet.recettecuisine.auth.identite.PersonneUserDetailsService;
import cdad.projet.recettecuisine.service.recette.RecetteContenuUpdater;
import cdad.projet.recettecuisine.api.controllers.recette.RecetteController;
import cdad.projet.recettecuisine.service.recette.RecettePublication;
import cdad.projet.recettecuisine.service.recette.RecetteServiceImpl;
import cdad.projet.recettecuisine.api.controllers.associations.RecetteTagController;
import cdad.projet.recettecuisine.service.associations.RecetteTagServiceImpl;
import cdad.projet.recettecuisine.auth.refresh.RefreshTokenService;
import cdad.projet.recettecuisine.api.controllers.recette.TagController;
import cdad.projet.recettecuisine.service.recette.TagServiceImpl;
import cdad.projet.recettecuisine.api.controllers.recette.UstensileController;
import cdad.projet.recettecuisine.service.recette.UstensileServiceImpl;

import jakarta.persistence.EntityManagerFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.orm.jpa.*;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Vrais JWT, contrôleurs, services, fichiers et transactions H2 mémoire. Aucun PostgreSQL utilisateur. */
@SpringBootTest(classes = ImageApiTest.Config.class, properties = {
        "app.auth.jwt-secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ImageApiTest {
    private static final Path DIRECTORY = directory();
    @Autowired MockMvc mvc;
    @Autowired AccessTokenService jwt;
    @Autowired PersonneRepository personnes;
    @Autowired ImgRepository images;
    @Autowired ImgService imageService;
    @Autowired PlatformTransactionManager transactions;
    private Long owner;
    private Long other;
    private Long standard;
    private String bearer;
    private final JsonMapper json = JsonMapper.builder().build();

    private static Path directory() {
        try { return Files.createTempDirectory(Path.of("/tmp/opencode"), "recette-image-test-"); }
        catch (java.io.IOException error) { throw new ExceptionInInitializerError(error); }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) { registry.add("app.images.directory", DIRECTORY::toString); }

    @AfterAll
    static void cleanup() throws Exception {
        // Seulement les fichiers de ce répertoire de test créé par cette classe, jamais un stockage utilisateur.
        try (var files = Files.list(DIRECTORY)) { for (Path file : files.toList()) Files.delete(file); }
        Files.delete(DIRECTORY);
    }

    private <T> T tx(Supplier<T> work) { return new TransactionTemplate(transactions).execute(status -> work.get()); }

    @BeforeEach
    void accounts() {
        tx(() -> {
            var image = new Img(); image.setRole(RoleImage.STANDARD); image = images.saveAndFlush(image); standard = image.getId();
            owner = createPersonne(image); other = createPersonne(image);
            return null;
        });
        bearer = "Bearer " + jwt.generateToken(owner).value();
    }

    private Long createPersonne(Img image) {
        var person = new Personne(); person.setPseudo("Cuisinier"); person.setAdresseMail(UUID.randomUUID() + "@example.com");
        person.setMotDePasse("hachage-de-fixture"); person.setImg(image);
        return personnes.saveAndFlush(person).getId();
    }

    private MockMultipartFile png() throws Exception { return new MockMultipartFile("file", "../../photo.png", "image/png", ImageSanitizerTest.picture("png", 16, 12)); }

    private Long upload() throws Exception {
        var result = mvc.perform(multipart("/api/v1/images/upload/").file(png()).header("Authorization", bearer))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("PERSONNELLE"))
                .andExpect(jsonPath("$.publicAccessible").value(false)).andExpect(jsonPath("$.type").value("PNG"))
                .andExpect(jsonPath("$.cleFichier").doesNotExist()).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).path("id").asLong();
    }

    private void profile(Long person, Long image, String authorization) throws Exception {
        mvc.perform(patch("/api/v1/personnes/" + person + "/").header("Authorization", authorization)
                .contentType(APPLICATION_JSON).content("{\"imgId\":" + image + "}"))
                .andExpect(status().isOk());
    }

    @Test
    void standardHasARealPublicPngButInactivePersonalBytesStayPrivate() throws Exception {
        mvc.perform(get("/api/v1/images/" + standard + "/fichier/"))
                .andExpect(status().isOk()).andExpect(content().contentType("image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        Long id = upload();
        mvc.perform(get("/api/v1/images/" + id + "/")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("La ressource demandée est introuvable (identifiant : " + id + ")."));
        mvc.perform(get("/api/v1/images/" + id + "/fichier/")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/images/" + id + "/fichier/").header("Authorization", "Bearer " + jwt.generateToken(other).value()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/images/" + id + "/fichier/").header("Authorization", bearer))
                .andExpect(status().isOk()).andExpect(content().contentType("image/png"))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
        var image = images.findById(id).orElseThrow();
        assertTrue(image.getCleFichier().matches("[0-9a-f-]{36}\\.png"));
        assertTrue(Files.isRegularFile(DIRECTORY.resolve(image.getCleFichier())));
    }

    @Test
    void useByProfilePublishesAndRemovingLastUseMakesItPrivateAgain() throws Exception {
        Long id = upload();
        profile(owner, id, bearer);
        mvc.perform(get("/api/v1/images/" + id + "/")).andExpect(status().isOk()).andExpect(jsonPath("$.publicAccessible").value(true));
        mvc.perform(get("/api/v1/images/" + id + "/fichier/")).andExpect(status().isOk());
        profile(owner, standard, bearer);
        mvc.perform(get("/api/v1/images/" + id + "/fichier/")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/images/" + id + "/").header("Authorization", bearer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.publicAccessible").value(false));
    }

    @Test
    void archivingAPublishedRecipeHidesItsImageButKeepsItsReference() throws Exception {
        Long id = upload();
        profile(owner, id, bearer);
        var created = mvc.perform(post("/api/v1/recettes/").header("Authorization", bearer).contentType(APPLICATION_JSON)
                .content("{\"titre\":\"Ma soupe\",\"categorie\":\"PLAT\",\"etat\":\"PUBLIC\",\"portions\":2,\"imgId\":" + id + "}"))
                .andExpect(status().isCreated()).andReturn();
        Long recipe = json.readTree(created.getResponse().getContentAsString()).path("id").asLong();
        profile(owner, standard, bearer);
        mvc.perform(get("/api/v1/images/" + id + "/fichier/")).andExpect(status().isOk());
        for (String etat : java.util.List.of("PRIVE", "ARCHIVE")) {
            mvc.perform(patch("/api/v1/recettes/" + recipe + "/").header("Authorization", bearer)
                    .contentType(APPLICATION_JSON).content("{\"etat\":\"" + etat + "\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.etat").value(etat));
            mvc.perform(get("/api/v1/recettes/" + recipe + "/"))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("Cette recette n'est pas disponible."));
            mvc.perform(get("/api/v1/recettes/" + recipe + "/").header("Authorization", bearer)).andExpect(status().isOk());
            mvc.perform(get("/api/v1/images/" + id + "/fichier/")).andExpect(status().isNotFound());
            assertTrue(images.isReferenced(id)); // PRIVE/ARCHIVE restent des usages, pas des publications.
            mvc.perform(delete("/api/v1/images/" + id + "/").header("Authorization", bearer)).andExpect(status().isConflict());
            mvc.perform(get("/api/v1/images/" + id + "/fichier/").header("Authorization", bearer)).andExpect(status().isOk());
        }
        mvc.perform(delete("/api/v1/recettes/" + recipe + "/").header("Authorization", bearer)).andExpect(status().isNoContent());
        assertTrue(images.isReferenced(id));
        mvc.perform(get("/api/v1/images/" + id + "/fichier/")).andExpect(status().isNotFound());
        String file = images.findById(id).orElseThrow().getCleFichier();
        mvc.perform(delete("/api/v1/images/" + id + "/").header("Authorization", bearer)).andExpect(status().isConflict());
        assertTrue(Files.exists(DIRECTORY.resolve(file)));
    }

    @Test
    void cannotPublishByForgingTheFlagChangeRoleOrAttachSomebodyElsesImage() throws Exception {
        Long id = upload();
        mvc.perform(patch("/api/v1/images/" + id + "/").header("Authorization", bearer).contentType(APPLICATION_JSON)
                .content("{\"publicAccessible\":true,\"cleFichier\":\"../../secret\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.publicAccessible").value(false));
        mvc.perform(patch("/api/v1/images/" + id + "/").header("Authorization", bearer).contentType(APPLICATION_JSON)
                .content("{\"role\":\"STANDARD\",\"proprietaireId\":null}"))
                .andExpect(status().isForbidden());
        profile(owner, id, bearer);
        mvc.perform(patch("/api/v1/personnes/" + other + "/").header("Authorization", "Bearer " + jwt.generateToken(other).value())
                .contentType(APPLICATION_JSON).content("{\"imgId\":" + id + "}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/images/" + standard + "/").header("Authorization", bearer)).andExpect(status().isForbidden());
    }

    @Test
    void replacingAndDeletingFilesRequireOwnershipAndWaitForCommit() throws Exception {
        Long id = upload();
        String before = images.findById(id).orElseThrow().getCleFichier();
        mvc.perform(multipart(org.springframework.http.HttpMethod.PUT, "/api/v1/images/" + id + "/fichier/").file(png())
                .header("Authorization", "Bearer " + jwt.generateToken(other).value())).andExpect(status().isNotFound());
        assertTrue(Files.exists(DIRECTORY.resolve(before)));
        mvc.perform(multipart(org.springframework.http.HttpMethod.PUT, "/api/v1/images/" + id + "/fichier/").file(png()).header("Authorization", bearer))
                .andExpect(status().isOk());
        String next = images.findById(id).orElseThrow().getCleFichier();
        assertNotEquals(before, next); assertFalse(Files.exists(DIRECTORY.resolve(before)));
        profile(owner, id, bearer);
        mvc.perform(delete("/api/v1/images/" + id + "/").header("Authorization", bearer)).andExpect(status().isConflict());
        assertTrue(Files.exists(DIRECTORY.resolve(next)));
        profile(owner, standard, bearer);
        mvc.perform(delete("/api/v1/images/" + id + "/").header("Authorization", bearer)).andExpect(status().isNoContent());
        assertFalse(Files.exists(DIRECTORY.resolve(next)));
    }

    @Test
    void privateImagesAreHiddenButPublicImagesRejectForeignMutationsWith403() throws Exception {
        Long id = upload();
        String foreign = "Bearer " + jwt.generateToken(other).value();
        mvc.perform(get("/api/v1/images/" + id + "/").header("Authorization", foreign)).andExpect(status().isNotFound());
        mvc.perform(patch("/api/v1/images/" + id + "/").header("Authorization", foreign)
                .contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/images/" + id + "/").header("Authorization", foreign)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/images/" + id + "/")).andExpect(status().isUnauthorized());

        profile(owner, id, bearer);
        assertTrue(images.isReferenced(id));
        mvc.perform(get("/api/v1/images/" + id + "/fichier/").header("Authorization", foreign)).andExpect(status().isOk());
        mvc.perform(patch("/api/v1/images/" + id + "/").header("Authorization", foreign)
                .contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(org.springframework.http.HttpMethod.PUT, "/api/v1/images/" + id + "/fichier/")
                .file(png()).header("Authorization", foreign)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/images/" + id + "/").header("Authorization", foreign)).andExpect(status().isForbidden());
    }

    @Test
    void rollbackDeletesNewFileAndPreservesThePreviouslyCommittedOne() throws Exception {
        Long id = upload();
        String before = images.findById(id).orElseThrow().getCleFichier();
        long count;
        try (var files = Files.list(DIRECTORY)) { count = files.count(); }
        var file = png();
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            // L'appel direct de remplacement a aussi besoin de l'identité : posée explicitement pour ce test technique.
            var context = org.springframework.security.core.context.SecurityContextHolder.createEmptyContext();
            var principal = new PersonnePrincipal(personnes.findById(owner).orElseThrow());
            context.setAuthentication(org.springframework.security.authentication.UsernamePasswordAuthenticationToken.authenticated(principal, null, java.util.List.of()));
            org.springframework.security.core.context.SecurityContextHolder.setContext(context);
            try { imageService.replaceFile(id, file); status.setRollbackOnly(); }
            finally { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }
        });
        assertEquals(before, images.findById(id).orElseThrow().getCleFichier());
        assertTrue(Files.exists(DIRECTORY.resolve(before)));
        try (var files = Files.list(DIRECTORY)) { assertEquals(count, files.count()); }
    }

    @Test
    void unauthorizedUploadAndFakeImagesNeverCreateFilesAndPaginationHidesPrivateEntries() throws Exception {
        long count;
        try (var files = Files.list(DIRECTORY)) { count = files.count(); }
        mvc.perform(multipart("/api/v1/images/upload/").file(png())).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/v1/images/upload/").file(new MockMultipartFile("file", "fake.png", "image/png", "<svg><script/></svg>".getBytes()))
                .header("Authorization", bearer)).andExpect(status().isBadRequest());
        try (var files = Files.list(DIRECTORY)) { assertEquals(count, files.count()); }
        Long id = upload();
        var anonymous = mvc.perform(get("/api/v1/images/").param("size", "100")).andExpect(status().isOk()).andReturn();
        var body = json.readTree(anonymous.getResponse().getContentAsString());
        for (var image : body.path("content")) assertTrue(image.path("publicAccessible").asBoolean());
        assertEquals(images.countVisible(null), body.path("page").path("totalElements").asLong());
        assertTrue(body.path("content").valueStream().noneMatch(image -> image.path("id").asLong() == id));
    }

    @Test
    void jpegIsServedAsJpegAndOversizedUploadsAreRejectedWithoutDiskWrite() throws Exception {
        var result = mvc.perform(multipart("/api/v1/images/upload/")
                .file(new MockMultipartFile("file", "photo.jpg", "image/jpeg", ImageSanitizerTest.picture("jpg", 12, 8)))
                .header("Authorization", bearer)).andExpect(status().isCreated()).andExpect(jsonPath("$.type").value("JPEG")).andReturn();
        Long id = json.readTree(result.getResponse().getContentAsString()).path("id").asLong();
        mvc.perform(get("/api/v1/images/" + id + "/fichier/").header("Authorization", bearer))
                .andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"));
        long count;
        try (var files = Files.list(DIRECTORY)) { count = files.count(); }
        mvc.perform(multipart("/api/v1/images/upload/").file(new MockMultipartFile("file", new byte[5 * 1024 * 1024 + 1]))
                .header("Authorization", bearer)).andExpect(status().isPayloadTooLarge());
        try (var files = Files.list(DIRECTORY)) { assertEquals(count, files.count()); }
    }

    @Test
    void missingFileIs404AndSymbolicLinksAreNeverFollowed() throws Exception {
        Long id = upload();
        var image = images.findById(id).orElseThrow();
        Path path = DIRECTORY.resolve(image.getCleFichier());
        Files.delete(path); // seulement ce fichier généré par ce test.
        mvc.perform(get("/api/v1/images/" + id + "/fichier/").header("Authorization", bearer)).andExpect(status().isNotFound());
        var system = images.findById(standard).orElseThrow();
        Files.createSymbolicLink(path, DIRECTORY.resolve(system.getCleFichier()));
        mvc.perform(get("/api/v1/images/" + id + "/fichier/").header("Authorization", bearer))
                .andExpect(status().isInternalServerError()).andExpect(content().string(not(containsString(DIRECTORY.toString()))));
        Files.delete(path); // supprime le lien de test, jamais sa cible.
        assertTrue(Files.exists(DIRECTORY.resolve(system.getCleFichier())));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = {DataSourceAutoConfiguration.class, HibernateJpaAutoConfiguration.class, LiquibaseAutoConfiguration.class})
    @EnableTransactionManagement
    @EnableJpaRepositories(basePackageClasses = ImgRepository.class)
    @ComponentScan(basePackageClasses = DtoMapperConfig.class)
    @Import({ApiSecurityConfig.class, AccessTokenServiceImpl.class, PersonneUserDetailsService.class, CurrentPersonne.class, ResourcePermissions.class,
            ImgController.class, PersonneController.class, RecetteController.class, GlobalExceptionHandler.class, PatchSupport.class,
            OpenApiConfiguration.class, JwtOpenApiConfiguration.class, ImgServiceImpl.class, PersonneServiceImpl.class,
             RecetteServiceImpl.class, RecetteContenuUpdater.class, RecettePublication.class, InscriptionServiceImpl.class,
             IngredientController.class, EtapeController.class, UstensileController.class, RecetteTagController.class,
             AvisController.class, ConsultationController.class, TagController.class,
             IngredientServiceImpl.class, EtapeServiceImpl.class, UstensileServiceImpl.class, RecetteTagServiceImpl.class,
             AvisServiceImpl.class, ConsultationServiceImpl.class, TagServiceImpl.class,
            ImageSanitizer.class, LocalImageStorage.class})
    static class Config {
        @Bean DataSource dataSource() {
            return new DriverManagerDataSource("jdbc:h2:mem:images_" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        }
        @Bean LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
            var factory = new LocalContainerEntityManagerFactoryBean(); factory.setDataSource(dataSource);
            factory.setPackagesToScan(Img.class.getPackageName()); factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop")); return factory;
        }
        @Bean PlatformTransactionManager transactionManager(EntityManagerFactory factory) { return new JpaTransactionManager(factory); }
        @Bean RefreshTokenService refreshTokenService() { return org.mockito.Mockito.mock(RefreshTokenService.class); }
    }
}
