package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.persistance.repositories.associations.AvisRepository;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.service.commons.exceptions.ConflictException;
import cdad.projet.recettecuisine.persistance.repositories.associations.ConsultationRepository;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.persistance.repositories.recette.EtapeRepository;
import cdad.projet.recettecuisine.persistance.repositories.ImgRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.IngredientRepository;
import cdad.projet.recettecuisine.service.recette.IngredientService;
import cdad.projet.recettecuisine.auth.access.AccessTokenService;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.auth.identite.PersonnePrincipal;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;
import cdad.projet.recettecuisine.persistance.repositories.associations.RecetteTagRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.TagRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.UstensileRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Politique de publication réelle : MVC, services, JPA/H2, contenus imbriqués et fichiers isolés. */
@SpringBootTest(classes = ImageApiTest.Config.class, properties = {
        "app.auth.jwt-secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RecettePublicationApiTest {
    private static final Path DIRECTORY = directory();
    @Autowired MockMvc mvc;
    @Autowired AccessTokenService jwt;
    @Autowired PersonneRepository personnes;
    @Autowired RecetteRepository recettes;
    @Autowired ImgRepository images;
    @Autowired IngredientRepository ingredients;
    @Autowired IngredientService ingredientService;
    @Autowired EtapeRepository etapes;
    @Autowired UstensileRepository ustensiles;
    @Autowired AvisRepository avis;
    @Autowired ConsultationRepository consultations;
    @Autowired RecetteTagRepository liens;
    @Autowired TagRepository tags;
    @Autowired PlatformTransactionManager transactions;
    private final JsonMapper json = JsonMapper.builder().build();
    private Long owner;
    private Long standard;
    private String bearer;

    private static Path directory() {
        try { return Files.createTempDirectory(Path.of("/tmp/opencode"), "recette-publication-test-"); }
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
            var image = new Img(); image.setRole(RoleImage.STANDARD); image = images.saveAndFlush(image); standard = image.getId();
            var personne = new Personne(); personne.setPseudo("Auteur");
            personne.setAdresseMail(UUID.randomUUID() + "@example.com");
            personne.setMotDePasse("hachage-fixture"); personne.setImg(image);
            return personnes.saveAndFlush(personne).getId();
        });
        bearer = "Bearer " + jwt.generateToken(owner).value();
    }

    private Map<String, Object> body(String etat, Long image, boolean withContent) {
        var body = new LinkedHashMap<String, Object>();
        body.put("titre", "Soupe figée"); body.put("description", "Description");
        body.put("categorie", "PLAT"); body.put("etat", etat); body.put("portions", 2); body.put("imgId", image);
        if (withContent) {
            body.put("ingredients", List.of(Map.of("texte", "Deux carottes")));
            body.put("etapes", List.of(Map.of("ordre", 1, "texte", "Couper"), Map.of("ordre", 2, "texte", "Cuire")));
            body.put("ustensiles", List.of(Map.of("texte", "Une casserole")));
        }
        return body;
    }

    private JsonNode create(Map<String, Object> body) throws Exception {
        return json.readTree(mvc.perform(post("/api/v1/recettes/").header("Authorization", bearer)
                .contentType(APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private JsonNode read(Long id) throws Exception {
        return json.readTree(mvc.perform(get("/api/v1/recettes/" + id + "/").header("Authorization", bearer))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private ResultActions patchRecipe(Long id, Map<String, ?> body) throws Exception {
        return mvc.perform(patch("/api/v1/recettes/" + id + "/").header("Authorization", bearer)
                .contentType(APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private Long tag() throws Exception {
        return json.readTree(mvc.perform(post("/api/v1/tags/").header("Authorization", bearer)
                .contentType(APPLICATION_JSON).content(json.writeValueAsString(Map.of("nom", UUID.randomUUID().toString()))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).path("id").asLong();
    }

    private CompositeId2Long key(Long first, Long second) {
        var key = new CompositeId2Long(); key.setCle1(first); key.setCle2(second); return key;
    }

    private void associate(Long recipe, Long tag) throws Exception {
        mvc.perform(post("/api/v1/recette-tags/").header("Authorization", bearer).contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("recetteId", recipe, "tagId", tag))))
                .andExpect(status().isCreated());
    }

    private void activity(Long recipe) throws Exception {
        mvc.perform(post("/api/v1/avis/").header("Authorization", bearer).contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("personneId", owner, "recetteId", recipe, "etoiles", 4))))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/consultations/").header("Authorization", bearer).contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("personneId", owner, "recetteId", recipe, "favori", true))))
                .andExpect(status().isCreated());
    }

    @Test
    void draftsRemainEditableAndPublicationDateCannotBeForgedOrReset() throws Exception {
        var input = body("PRIVE", standard, true);
        input.put("datePublication", "2000-01-01T00:00:00Z");
        var draft = create(input); Long id = draft.path("id").asLong();
        assertTrue(draft.path("datePublication").isNull());
        assertFalse(draft.has("dateCreation")); assertFalse(draft.has("dateModification"));
        patchRecipe(id, Map.of("titre", "Brouillon corrigé")).andExpect(status().isOk());
        Long ingredient = draft.path("ingredients").get(0).path("id").asLong();
        mvc.perform(patch("/api/v1/ingredients/" + ingredient + "/").header("Authorization", bearer)
                .contentType(APPLICATION_JSON).content("{\"texte\":\"Trois carottes\"}"))
                .andExpect(status().isOk());
        assertEquals("Trois carottes", read(id).path("ingredients").get(0).path("texte").asString());
        assertTrue(read(id).path("datePublication").isNull());

        patchRecipe(id, Map.of("etat", "PUBLIC")).andExpect(status().isOk());
        String first = read(id).path("datePublication").asString();
        assertNotNull(first);
        for (String state : List.of("PRIVE", "ARCHIVE", "PUBLIC")) {
            patchRecipe(id, Map.of("etat", state, "datePublication", "2000-01-01T00:00:00Z"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.datePublication").value(first));
        }
        var reset = new LinkedHashMap<String, Object>(); reset.put("datePublication", null);
        patchRecipe(id, reset).andExpect(status().isOk()).andExpect(jsonPath("$.datePublication").value(first));
    }

    @Test
    void publishedRecipeRejectsEveryScalarImageAndNestedContentChangeInEveryState() throws Exception {
        var recipe = create(body("PUBLIC", standard, true)); Long id = recipe.path("id").asLong();
        patchRecipe(id, Map.of("etat", "PRIVE", "titre", "Changement interdit")).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/recettes/" + id + "/")).andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("PUBLIC")); // Le changement d'état est lui aussi annulé.
        List<Map<String, ?>> changes = List.of(Map.of("titre", "Une autre recette"), Map.of("description", "Autre"),
                Map.of("categorie", "DESSERT"), Map.of("portions", 3), Map.of("preparationMinutes", 10),
                Map.of("cuissonMinutes", 10), Map.of("reposMinutes", 10), Map.of("conseils", "Autres conseils"),
                Map.of("ingredients", List.of()), Map.of("etapes", List.of()), Map.of("ustensiles", List.of()));
        for (String state : List.of("PUBLIC", "PRIVE", "ARCHIVE")) {
            patchRecipe(id, Map.of("etat", state)).andExpect(status().isOk());
            for (Map<String, ?> change : changes) {
                patchRecipe(id, change).andExpect(status().isConflict())
                        .andExpect(jsonPath("$.detail").value("Une recette déjà publiée ne peut plus être modifiée. Créez une nouvelle recette pour proposer une autre version."));
            }
        }
        var unchanged = read(id);
        assertEquals("Soupe figée", unchanged.path("titre").asString());
        assertEquals(1, unchanged.path("ingredients").size());
        assertEquals(2, unchanged.path("etapes").size());

        Long otherImage = json.readTree(mvc.perform(multipart("/api/v1/images/upload/").header("Authorization", bearer)
                .file(new MockMultipartFile("file", "photo.png", "image/png", ImageSanitizerTest.picture("png", 8, 8))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).path("id").asLong();
        patchRecipe(id, Map.of("imgId", otherImage)).andExpect(status().isConflict());
        assertEquals(standard.longValue(), read(id).path("imgId").asLong());
    }

    @Test
    void identicalPutIsAcceptedButChangingOrOmittingPublishedChildrenIsRejected() throws Exception {
        var recipe = create(body("PUBLIC", standard, true)); Long id = recipe.path("id").asLong();
        var same = body("PUBLIC", standard, false);
        for (String collection : List.of("ingredients", "etapes", "ustensiles")) same.put(collection, recipe.path(collection));
        mvc.perform(put("/api/v1/recettes/" + id + "/").header("Authorization", bearer)
                .contentType(APPLICATION_JSON).content(json.writeValueAsString(same))).andExpect(status().isOk());
        mvc.perform(put("/api/v1/recettes/" + id + "/").header("Authorization", bearer)
                .contentType(APPLICATION_JSON).content(json.writeValueAsString(body("PUBLIC", standard, false))))
                .andExpect(status().isConflict());
        patchRecipe(id, Map.of("ingredients", List.of(Map.of("id", recipe.path("ingredients").get(0).path("id").asLong(), "texte", "Autre texte"))))
                .andExpect(status().isConflict());
    }

    @Test
    void individualContentRoutesAndMovesCannotBypassThePublicationFreeze() throws Exception {
        var recipe = create(body("PRIVE", standard, true)); Long id = recipe.path("id").asLong();
        Long linkedTag = tag(); associate(id, linkedTag);
        patchRecipe(id, Map.of("etat", "PUBLIC")).andExpect(status().isOk());
        for (String resource : List.of("ingredients", "etapes", "ustensiles")) {
            Long child = recipe.path(resource).get(0).path("id").asLong();
            mvc.perform(patch("/api/v1/" + resource + "/" + child + "/").header("Authorization", bearer)
                    .contentType(APPLICATION_JSON).content("{\"texte\":\"Autre texte\"}"))
                    .andExpect(status().isConflict());
            mvc.perform(delete("/api/v1/" + resource + "/" + child + "/").header("Authorization", bearer))
                    .andExpect(status().isConflict());
            var childBody = new LinkedHashMap<String, Object>(); childBody.put("recetteId", id); childBody.put("texte", "Nouveau");
            if (resource.equals("etapes")) childBody.put("ordre", 3);
            mvc.perform(post("/api/v1/" + resource + "/").header("Authorization", bearer)
                    .contentType(APPLICATION_JSON).content(json.writeValueAsString(childBody)))
                    .andExpect(status().isConflict());
        }
        mvc.perform(delete("/api/v1/recette-tags/" + id + "/" + linkedTag + "/").header("Authorization", bearer))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/recette-tags/").header("Authorization", bearer).contentType(APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("recetteId", id, "tagId", tag())))).andExpect(status().isConflict());

        var draft = create(body("PRIVE", standard, true)); Long draftId = draft.path("id").asLong();
        Long publishedChild = recipe.path("ingredients").get(0).path("id").asLong();
        Long draftChild = draft.path("ingredients").get(0).path("id").asLong();
        mvc.perform(patch("/api/v1/ingredients/" + publishedChild + "/").header("Authorization", bearer)
                .contentType(APPLICATION_JSON).content("{\"recetteId\":" + draftId + "}"))
                .andExpect(status().isConflict());
        mvc.perform(patch("/api/v1/ingredients/" + draftChild + "/").header("Authorization", bearer)
                .contentType(APPLICATION_JSON).content("{\"recetteId\":" + id + "}"))
                .andExpect(status().isConflict());
        assertEquals(draftId.longValue(), ingredients.findById(draftChild).orElseThrow().getRecette().getId());
    }

    @Test
    void deletingPublishedRecipeArchivesItAndPreservesFavoritesReviewsTagsAndContents() throws Exception {
        var recipe = create(body("PRIVE", standard, true)); Long id = recipe.path("id").asLong();
        Long tag = tag(); associate(id, tag);
        patchRecipe(id, Map.of("etat", "PUBLIC")).andExpect(status().isOk()); activity(id);
        String first = read(id).path("datePublication").asString();
        mvc.perform(delete("/api/v1/recettes/" + id + "/").header("Authorization", bearer)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/recettes/" + id + "/")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Cette recette n'est pas disponible."));
        var archived = read(id);
        assertEquals("ARCHIVE", archived.path("etat").asString());
        assertEquals(first, archived.path("datePublication").asString());
        assertEquals(1, archived.path("ingredients").size());
        assertTrue(avis.existsById(key(owner, id))); assertTrue(consultations.existsById(key(owner, id)));
        assertTrue(liens.existsById(key(id, tag)));
        patchRecipe(id, Map.of("etat", "PUBLIC")).andExpect(status().isOk()).andExpect(jsonPath("$.datePublication").value(first));
        mvc.perform(get("/api/v1/recettes/" + id + "/")).andExpect(status().isOk());
    }

    @Test
    void deletingNeverPublishedRecipeCleansOnlyItsOwnDependents() throws Exception {
        var recipe = create(body("PRIVE", standard, true)); Long id = recipe.path("id").asLong();
        Long tag = tag(); associate(id, tag); activity(id);
        Long ingredient = recipe.path("ingredients").get(0).path("id").asLong();
        Long step = recipe.path("etapes").get(0).path("id").asLong();
        Long utensil = recipe.path("ustensiles").get(0).path("id").asLong();
        mvc.perform(delete("/api/v1/recettes/" + id + "/").header("Authorization", bearer)).andExpect(status().isNoContent());
        assertFalse(recettes.existsById(id)); assertFalse(ingredients.existsById(ingredient));
        assertFalse(etapes.existsById(step)); assertFalse(ustensiles.existsById(utensil));
        assertFalse(avis.existsById(key(owner, id))); assertFalse(consultations.existsById(key(owner, id)));
        assertFalse(liens.existsById(key(id, tag)));
        assertTrue(tags.existsById(tag)); assertTrue(images.existsById(standard)); assertTrue(personnes.existsById(owner));
    }

    @Test
    void publishedPhotoCannotBeReplacedEvenAfterArchiving() throws Exception {
        Long image = json.readTree(mvc.perform(multipart("/api/v1/images/upload/").header("Authorization", bearer)
                .file(new MockMultipartFile("file", "photo.png", "image/png", ImageSanitizerTest.picture("png", 8, 8))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).path("id").asLong();
        Long id = create(body("PUBLIC", image, false)).path("id").asLong();
        String key = images.findById(image).orElseThrow().getCleFichier();
        for (String state : List.of("PUBLIC", "PRIVE", "ARCHIVE")) {
            patchRecipe(id, Map.of("etat", state)).andExpect(status().isOk());
            mvc.perform(multipart(HttpMethod.PUT, "/api/v1/images/" + image + "/fichier/").header("Authorization", bearer)
                    .file(new MockMultipartFile("file", "autre.png", "image/png", ImageSanitizerTest.picture("png", 16, 16))))
                    .andExpect(status().isConflict());
            assertEquals(key, images.findById(image).orElseThrow().getCleFichier());
        }
        assertTrue(Files.isRegularFile(DIRECTORY.resolve(key)));
    }

    @Test
    void publicationWaitsForAnInProgressChildMutationAndFreezesItsCommittedContent() throws Exception {
        var draft = create(body("PRIVE", standard, true)); Long recipe = draft.path("id").asLong();
        Long child = draft.path("ingredients").get(0).path("id").asLong();
        var changed = new CountDownLatch(1);
        var finish = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var mutation = executor.submit(() -> new TransactionTemplate(transactions).execute(status -> {
                var principal = new PersonnePrincipal(personnes.findById(owner).orElseThrow());
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of()));
                SecurityContextHolder.setContext(context);
                try {
                    ingredientService.updateWith(child, ingredient -> ingredient.setTexte("Contenu final avant publication"));
                    changed.countDown();
                    try {
                        if (!finish.await(15, TimeUnit.SECONDS)) throw new IllegalStateException("Modification concurrente non terminée.");
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(error);
                    }
                    return null;
                } finally { SecurityContextHolder.clearContext(); }
            }));
            var publishing = new CountDownLatch(1);
            try {
                assertTrue(changed.await(15, TimeUnit.SECONDS));
                var publication = executor.submit(() -> {
                    publishing.countDown();
                    patchRecipe(recipe, Map.of("etat", "PUBLIC")).andExpect(status().isOk());
                    return null;
                });
                assertTrue(publishing.await(15, TimeUnit.SECONDS));
                assertThrows(TimeoutException.class, () -> publication.get(200, TimeUnit.MILLISECONDS));
                finish.countDown();
                mutation.get(15, TimeUnit.SECONDS);
                publication.get(15, TimeUnit.SECONDS);
            } finally { finish.countDown(); }
        }
        var published = read(recipe);
        assertEquals("PUBLIC", published.path("etat").asString());
        assertFalse(published.path("datePublication").isNull());
        assertEquals("Contenu final avant publication", published.path("ingredients").get(0).path("texte").asString());
    }

    @Test
    void aChildLoadedBeforePublicationCannotUseItsStaleParentToEditAfterwards() throws Exception {
        var draft = create(body("PRIVE", standard, true)); Long recipe = draft.path("id").asLong();
        Long child = draft.path("ingredients").get(0).path("id").asLong();
        var loaded = new CountDownLatch(1);
        var finish = new CountDownLatch(1);
        try (var executor = Executors.newSingleThreadExecutor()) {
            var mutation = executor.submit(() -> new TransactionTemplate(transactions).execute(status -> {
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                        new PersonnePrincipal(personnes.findById(owner).orElseThrow()), null, List.of()));
                SecurityContextHolder.setContext(context);
                try {
                    var ingredient = ingredients.findById(child).orElseThrow();
                    assertNull(ingredient.getRecette().getDatePublication()); // Parent chargé en cache avant publication.
                    loaded.countDown();
                    try {
                        if (!finish.await(15, TimeUnit.SECONDS)) throw new IllegalStateException("Publication concurrente non terminée.");
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(error);
                    }
                    ingredientService.updateWith(child, entity -> entity.setTexte("Modification périmée"));
                    return null;
                } finally { SecurityContextHolder.clearContext(); }
            }));
            try {
                assertTrue(loaded.await(15, TimeUnit.SECONDS));
                patchRecipe(recipe, Map.of("etat", "PUBLIC")).andExpect(status().isOk());
            } finally { finish.countDown(); }
            var error = assertThrows(ExecutionException.class, () -> mutation.get(15, TimeUnit.SECONDS));
            assertInstanceOf(cdad.projet.recettecuisine.service.commons.exceptions.ConflictException.class, error.getCause());
        }
        assertEquals("Deux carottes", read(recipe).path("ingredients").get(0).path("texte").asString());
    }
}
