package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.persistance.repositories.ImgRepository;
import cdad.projet.recettecuisine.auth.access.AccessTokenService;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Créations strictes et collisions réelles : MVC, services et H2 isolé, sans PostgreSQL utilisateur. */
@SpringBootTest(classes = ImageApiTest.Config.class, properties = {
        "app.auth.jwt-secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ApiConflictsTest {
    private static final Path DIRECTORY = directory();
    @Autowired MockMvc mvc;
    @Autowired AccessTokenService jwt;
    @Autowired PersonneRepository personnes;
    @Autowired ImgRepository images;
    @Autowired PlatformTransactionManager transactions;
    private final JsonMapper json = JsonMapper.builder().build();
    private Long owner;
    private Long image;
    private String bearer;

    private static Path directory() {
        try { return Files.createTempDirectory(Path.of("/tmp/opencode"), "recette-conflicts-test-"); }
        catch (java.io.IOException error) { throw new ExceptionInInitializerError(error); }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) { registry.add("app.images.directory", DIRECTORY::toString); }

    @AfterAll
    static void cleanup() throws Exception {
        try (var files = Files.list(DIRECTORY)) { for (Path file : files.toList()) Files.delete(file); }
        Files.delete(DIRECTORY);
    }

    @BeforeEach
    void account() {
        owner = new TransactionTemplate(transactions).execute(status -> {
            var standard = new Img(); standard.setRole(RoleImage.STANDARD); standard = images.saveAndFlush(standard); image = standard.getId();
            var person = new Personne(); person.setPseudo("Auteur"); person.setImg(standard);
            person.setAdresseMail(UUID.randomUUID() + "@example.com"); person.setMotDePasse("hachage-fixture");
            return personnes.saveAndFlush(person).getId();
        });
        bearer = "Bearer " + jwt.generateToken(owner).value();
    }

    private ResultActions postJson(String resource, Map<String, ?> body) throws Exception {
        return mvc.perform(post("/api/v1/" + resource + "/").header("Authorization", bearer)
                .contentType(APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private Long createdId(String resource, Map<String, ?> body) throws Exception {
        return json.readTree(postJson(resource, body).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).path("id").asLong();
    }

    private Long recipe(String state) throws Exception {
        return createdId("recettes", Map.of("titre", "Soupe de test", "categorie", "PLAT", "etat", state, "portions", 2, "imgId", image));
    }

    private Long tag() throws Exception { return createdId("tags", Map.of("nom", UUID.randomUUID().toString())); }

    private JsonNode read(String resource, String id) throws Exception {
        return json.readTree(mvc.perform(get("/api/v1/" + resource + "/" + id + "/").header("Authorization", bearer))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    @Test
    void repeatedReviewsAndConsultationsAreConflictsAndNeverOverwriteExistingActivity() throws Exception {
        Long recipe = recipe("PUBLIC");
        postJson("avis", Map.of("personneId", owner, "recetteId", recipe, "etoiles", 4)).andExpect(status().isCreated());
        postJson("avis", Map.of("personneId", owner, "recetteId", recipe, "etoiles", 1)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Vous avez déjà laissé un avis sur cette recette."));
        assertEquals(4, read("avis", owner + "/" + recipe).path("etoiles").asInt());

        postJson("consultations", Map.of("personneId", owner, "recetteId", recipe, "favori", true)).andExpect(status().isCreated());
        postJson("consultations", Map.of("personneId", owner, "recetteId", recipe, "favori", false)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Une consultation existe déjà pour cette recette. Modifiez-la au lieu de la recréer."));
        assertTrue(read("consultations", owner + "/" + recipe).path("favori").asBoolean());
    }

    @Test
    void repeatingARecipeTagLinkIsAConflictButTheGlobalTagStillExists() throws Exception {
        Long recipe = recipe("PRIVE"); Long tag = tag();
        var link = Map.of("recetteId", recipe, "tagId", tag);
        postJson("recette-tags", link).andExpect(status().isCreated());
        postJson("recette-tags", link).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Ce tag est déjà associé à cette recette."));
        assertEquals(tag.longValue(), read("recette-tags", recipe + "/" + tag).path("tagId").asLong());
        read("tags", tag.toString());
    }

    @Test
    void duplicateStepOrdersAreRejectedInPostPatchPutAndMovesWithoutLosingTheOldState() throws Exception {
        Long recipe = recipe("PRIVE");
        Long first = createdId("etapes", Map.of("recetteId", recipe, "ordre", 1, "texte", "Première étape"));
        Long second = createdId("etapes", Map.of("recetteId", recipe, "ordre", 2, "texte", "Deuxième étape"));
        postJson("etapes", Map.of("recetteId", recipe, "ordre", 1, "texte", "Doublon"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("Cet ordre est déjà utilisé dans cette recette."));
        mvc.perform(patch("/api/v1/etapes/" + second + "/").header("Authorization", bearer)
                .contentType(APPLICATION_JSON).content("{\"ordre\":1}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/v1/etapes/" + second + "/").header("Authorization", bearer).contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("recetteId", recipe, "ordre", 1, "texte", "À annuler"))))
                .andExpect(status().isConflict());
        var unchanged = read("etapes", second.toString());
        assertEquals(2, unchanged.path("ordre").asInt()); assertEquals("Deuxième étape", unchanged.path("texte").asString());

        mvc.perform(patch("/api/v1/etapes/" + first + "/").header("Authorization", bearer)
                .contentType(APPLICATION_JSON).content("{\"ordre\":1,\"texte\":\"Correction\"}"))
                .andExpect(status().isOk()); // Conserver sa propre position n'est pas un doublon.

        Long target = recipe("PRIVE");
        createdId("etapes", Map.of("recetteId", target, "ordre", 1, "texte", "Position occupée"));
        mvc.perform(patch("/api/v1/etapes/" + second + "/").header("Authorization", bearer).contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("recetteId", target, "ordre", 1))))
                .andExpect(status().isConflict());
        assertEquals(recipe.longValue(), read("etapes", second.toString()).path("recetteId").asLong());
    }

    @ParameterizedTest
    @ValueSource(strings = {"avis", "consultations", "recette-tags"})
    void concurrentPostsCreateExactlyOneAssociationAndReturnOneConflict(String resource) throws Exception {
        Long recipe = recipe(resource.equals("recette-tags") ? "PRIVE" : "PUBLIC");
        var body = new LinkedHashMap<String, Object>(); body.put("recetteId", recipe);
        if (resource.equals("recette-tags")) body.put("tagId", tag());
        else {
            body.put("personneId", owner);
            if (resource.equals("avis")) body.put("etoiles", 4);
            else body.put("favori", true);
        }
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<Integer> post = () -> {
                ready.countDown();
                if (!start.await(15, TimeUnit.SECONDS)) throw new IllegalStateException("Départ concurrent non reçu.");
                return postJson(resource, body).andReturn().getResponse().getStatus();
            };
            var first = executor.submit(post); var second = executor.submit(post);
            try { assertTrue(ready.await(15, TimeUnit.SECONDS)); }
            finally { start.countDown(); }
            var statuses = java.util.stream.Stream.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS)).sorted().toList();
            assertEquals(List.of(201, 409), statuses);
        }
    }
}
