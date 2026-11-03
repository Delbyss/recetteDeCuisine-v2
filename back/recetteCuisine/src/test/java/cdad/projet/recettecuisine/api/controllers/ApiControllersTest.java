package cdad.projet.recettecuisine.api.controllers;

import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.api.controllers.associations.AvisController;
import cdad.projet.recettecuisine.service.associations.AvisService;
import cdad.projet.recettecuisine.persistance.commons.BasePersistable;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.api.controllers.associations.ConsultationController;
import cdad.projet.recettecuisine.service.associations.ConsultationService;
import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.api.controllers.recette.EtapeController;
import cdad.projet.recettecuisine.service.recette.EtapeService;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.api.erreurs.GlobalExceptionHandler;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.service.img.ImgService;
import cdad.projet.recettecuisine.api.controllers.recette.IngredientController;
import cdad.projet.recettecuisine.service.recette.IngredientService;
import cdad.projet.recettecuisine.service.InscriptionServiceImpl;
import cdad.projet.recettecuisine.api.mappers.commons.JpaEntityReferences;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import cdad.projet.recettecuisine.api.config.OpenApiConfiguration;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.service.PersonneService;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.api.controllers.recette.RecetteController;
import cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper;
import cdad.projet.recettecuisine.service.recette.RecetteService;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.api.controllers.associations.RecetteTagController;
import cdad.projet.recettecuisine.service.associations.RecetteTagService;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.api.controllers.recette.TagController;
import cdad.projet.recettecuisine.service.recette.TagService;
import cdad.projet.recettecuisine.api.controllers.recette.UstensileController;
import cdad.projet.recettecuisine.service.recette.UstensileService;
import cdad.projet.recettecuisine.utils.copiecontraintes.VerificationCopieDemarrage;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.*;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Vrai MVC/Springdoc en mémoire ; aucun serveur réseau, datasource ou JPA auto-configuré. */
@SpringBootTest(classes = ApiControllersTest.WebConfig.class, webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {"spring.jpa.hibernate.ddl-auto=none", "springdoc.api-docs.enabled=true"})
@AutoConfigureMockMvc(addFilters = false)
class ApiControllersTest {
    @Autowired MockMvc mvc;
    @Autowired Stores stores;
    private final PasswordEncoder passwords = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();

    @BeforeEach
    void reset() {
        stores.data.clear();
        stores.calls.clear();
        var recipe = new Recette();
        recipe.setId(1L);
        recipe.setVersion(3L);
        recipe.setTitre("Soupe");
        recipe.setDescription("Description existante");
        recipe.setCategorie(Categorie.PLAT);
        recipe.setEtat(cdad.projet.recettecuisine.persistance.enums.EtatRecette.PUBLIC);
        recipe.setPortions(2);
        stores.forType(RecetteService.class).put(1L, recipe);
        var account = new Personne();
        account.setId(1L);
        account.setPseudo("cuisinier");
        account.setAdresseMail("test@example.com");
        account.setMotDePasse("HASH_A_CONSERVER");
        stores.forType(PersonneService.class).put(1L, account);
        var view = new Consultation();
        view.getId().setCle1(1L);
        view.getId().setCle2(2L);
        view.setFavori(true);
        stores.forType(ConsultationService.class).put(view.getId(), view);
        var review = new Avis();
        review.getId().setCle1(1L);
        review.getId().setCle2(2L);
        review.setEtoiles(4);
        review.setCommentaire("Déjà essayé");
        stores.forType(AvisService.class).put(review.getId(), review);
        var tag = new RecetteTag();
        tag.getId().setCle1(1L);
        tag.getId().setCle2(2L);
        stores.forType(RecetteTagService.class).put(tag.getId(), tag);
    }

    @Test
    void listsArePagedAndPathsEndWithSlash() throws Exception {
        mvc.perform(get("/api/v1/recettes/")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].titre").value("Soupe"));
        mvc.perform(get("/api/v1/recettes/1/")).andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(3));
    }

    @Test
    void postRequiresCompleteInput() throws Exception {
        mvc.perform(post("/api/v1/recettes/").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/recettes/").contentType(APPLICATION_JSON).content("""
                {"titre":"Gâteau", "categorie":"DESSERT", "etat":"PUBLIC", "portions":4, "imgId":2}
                """)).andExpect(status().isCreated()).andExpect(jsonPath("$.titre").value("Gâteau"));
    }

    @Test
    void titleMinimumIsInjectedForPostPutAndPatch() throws Exception {
        String invalid = """
                {"titre":"ab", "categorie":"PLAT", "portions":2, "auteurId":1, "imgId":2}
                """;
        mvc.perform(post("/api/v1/recettes/").contentType(APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/recettes/1/").contentType(APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/v1/recettes/1/").contentType(APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/v1/recettes/1/").contentType(APPLICATION_JSON).content("""
                {"titre":"abc", "categorie":"PLAT", "portions":2}
                """))
                .andExpect(status().isOk());
    }

    @Test
    void putReplacesEditableFieldsAndClearsOmittedOptionalValues() throws Exception {
        mvc.perform(put("/api/v1/recettes/1/").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/recettes/1/").contentType(APPLICATION_JSON).content("""
                {"titre":"Nouvelle soupe", "categorie":"PLAT", "etat":"PUBLIC", "portions":3, "imgId":2}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.titre").value("Nouvelle soupe"))
                .andExpect(jsonPath("$.version").value(3));
        assertNull(recipe().getDescription());
        assertEquals(1L, recipe().getId());
    }

    @Test
    void patchDistinguishesAbsentAndNullAndPreservesTechnicalFields() throws Exception {
        mvc.perform(patch("/api/v1/recettes/1/").contentType(APPLICATION_JSON)
                .content("""
                        {"portions":5, "description":null, "id":{"invalide":true}, "version":99,
                         "archive":true, "datePublication":"2020-01-01T00:00:00Z", "inconnu":123}
                        """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.titre").value("Soupe"))
                .andExpect(jsonPath("$.description").doesNotExist())
                .andExpect(jsonPath("$.portions").value(5))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.version").value(3))
                .andExpect(jsonPath("$.etat").value("PUBLIC"));
        mvc.perform(patch("/api/v1/recettes/1/").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.titre").value("Soupe"))
                .andExpect(jsonPath("$.portions").value(5));
        assertNull(recipe().getDescription());
        assertNull(recipe().getDatePublication());
        assertEquals(2, stores.calls.get(RecetteService.class).get("updateComplete"));
        assertFalse(stores.calls.get(RecetteService.class).containsKey("getById"));
    }

    @Test
    void patchKeepsZeroAndDoesNotValidateTheWholeAssembledState() throws Exception {
        // Cet ancien état incomplet ne doit pas déclencher une seconde validation complète.
        recipe().setTitre(null);
        mvc.perform(patch("/api/v1/recettes/1/").contentType(APPLICATION_JSON)
                .content("{\"preparationMinutes\":0}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.preparationMinutes").value(0))
                .andExpect(jsonPath("$.description").value("Description existante"));
        assertNull(recipe().getTitre());
        assertEquals(2, recipe().getPortions());
    }

    @Test
    void invalidPatchValuesAndTypesAreRejectedBeforeAnyServiceCall() throws Exception {
        for (String body : new String[]{"{\"titre\":null}", "{\"titre\":\" \"}", "{\"titre\":\"ab\"}",
                "{\"portions\":0}", "{\"portions\":null}", "{\"portions\":{}}", "{\"titre\":[]}",
                "{\"categorie\":\"INCONNUE\"}", "{\"titre\":\"" + "x".repeat(151) + "\"}",
                "[]", "42", "null", "{\"titre\":"}) {
            mvc.perform(patch("/api/v1/recettes/999/").contentType(APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertTrue(stores.calls.isEmpty(), "Aucun appel de service pour une entrée PATCH invalide");
        mvc.perform(patch("/api/v1/recettes/999/").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
        assertEquals(1, stores.calls.get(RecetteService.class).get("updateComplete"));
    }

    @Test
    void patchStillValidatesProvidedValues() throws Exception {
        for (String json : new String[]{"{\"titre\":\"   \"}", "{\"portions\":1001}", "{\"portions\":0}",
                "{\"preparationMinutes\":-1}",
                "{\"titre\":\"" + "x".repeat(151) + "\"}"}) {
            mvc.perform(patch("/api/v1/recettes/1/").contentType(APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(patch("/api/v1/personnes/1/").contentType(APPLICATION_JSON)
                .content("{\"adresseMail\":\"invalide\"}"))
                .andExpect(status().isBadRequest());
        // L'auteur n'est plus un champ d'entrée : un ancien client ne peut ni l'imposer ni le retirer.
        var author = new Personne(); author.setId(7L);
        recipe().setAuteur(author);
        for (String body : new String[]{"{\"auteurId\":-1}", "{\"auteurId\":null}", "{\"auteurId\":{\"id\":2}}"}) {
            mvc.perform(patch("/api/v1/recettes/1/").contentType(APPLICATION_JSON).content(body))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.auteurId").value(7));
            assertSame(author, recipe().getAuteur());
        }
    }

    @Test
    void mandatoryRelationNullsAreRejectedBeforeLoadingButAbsentRelationsRemainAllowed() throws Exception {
        Map<String, String> relations = Map.of(
                "ingredients", "recetteId", "etapes", "recetteId", "ustensiles", "recetteId",
                "recettes", "imgId", "personnes", "imgId");
        for (var relation : relations.entrySet()) {
            mvc.perform(patch("/api/v1/" + relation.getKey() + "/999/").contentType(APPLICATION_JSON)
                    .content("{\"" + relation.getValue() + "\":null}"))
                    .andExpect(status().isBadRequest());
        }
        assertTrue(stores.calls.isEmpty(), "Une relation obligatoire nulle est refusée avant tout service");
        for (String resource : relations.keySet()) {
            mvc.perform(patch("/api/v1/" + resource + "/999/").contentType(APPLICATION_JSON).content("{}"))
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    void personRegistrationRequiresPasswordAndUpdatesPreserveHash() throws Exception {
        mvc.perform(post("/api/v1/personnes/").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/v1/personnes/1/").contentType(APPLICATION_JSON)
                .content("""
                        {"pseudo":"nouveau", "adresseMail":"test@example.com", "motDePasse":"AutreSecret456!"}
                        """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pseudo").value("nouveau"))
                .andExpect(jsonPath("$.motDePasse").doesNotExist());
        assertEquals("HASH_A_CONSERVER", ((Personne) stores.forType(PersonneService.class).get(1L)).getMotDePasse());
    }

    @Test
    void registrationStoresABcryptHashAndNeverReturnsThePassword() throws Exception {
        mvc.perform(post("/api/v1/personnes/").contentType(APPLICATION_JSON).content("""
                {"pseudo":"nouveau", "adresseMail":"nouveau@example.com", "imgId":2,
                 "motDePasse":"MonSecret123!", "id":123, "archive":true}
                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.pseudo").value("nouveau"))
                .andExpect(jsonPath("$.motDePasse").doesNotExist())
                .andExpect(jsonPath("$.archive").value(false));
        var person = (Personne) stores.forType(PersonneService.class).get(99L);
        assertNotEquals("MonSecret123!", person.getMotDePasse());
        assertTrue(passwords.matches("MonSecret123!", person.getMotDePasse()));
        for (String password : new String[]{"", "court", "é".repeat(37)}) {
            String body = "{\"pseudo\":\"nouveau\",\"adresseMail\":\"a@example.com\",\"imgId\":2,\"motDePasse\":\"" + password + "\"}";
            mvc.perform(post("/api/v1/personnes/").contentType(APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/v1/personnes/").contentType(APPLICATION_JSON).content("""
                {"pseudo":"nouveau", "adresseMail":"a@example.com", "imgId":2}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("motDePasse"));
    }

    @Test
    void compositeRoutesKeepTheirIdentityAndAcceptFalseInPatch() throws Exception {
        mvc.perform(patch("/api/v1/consultations/1/2/").contentType(APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.favori").value(true));
        mvc.perform(patch("/api/v1/consultations/1/2/").contentType(APPLICATION_JSON)
                .content("{\"favori\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.favori").value(false))
                .andExpect(jsonPath("$.personneId").value(1)).andExpect(jsonPath("$.recetteId").value(2));
        mvc.perform(patch("/api/v1/consultations/1/2/").contentType(APPLICATION_JSON)
                .content("{\"recetteId\":999}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/consultations/1/2/").contentType(APPLICATION_JSON)
                .content("{\"personneId\":1,\"recetteId\":2}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void compositePatchIdentitiesAndPrimitiveNullAreCheckedBeforeLoading() throws Exception {
        for (String resource : new String[]{"consultations", "avis", "recette-tags"}) {
            String first = resource.equals("recette-tags") ? "recetteId" : "personneId";
            String second = resource.equals("recette-tags") ? "tagId" : "recetteId";
            for (String body : new String[]{"{\"" + first + "\":null}", "{\"" + second + "\":null}",
                    "{\"" + first + "\":999}", "{\"" + second + "\":999}"}) {
                mvc.perform(patch("/api/v1/" + resource + "/1/2/").contentType(APPLICATION_JSON).content(body))
                        .andExpect(status().isBadRequest());
            }
        }
        mvc.perform(patch("/api/v1/consultations/1/2/").contentType(APPLICATION_JSON)
                .content("{\"favori\":null}"))
                .andExpect(status().isBadRequest());
        assertTrue(stores.calls.isEmpty());
        mvc.perform(patch("/api/v1/avis/1/2/").contentType(APPLICATION_JSON)
                .content("{\"personneId\":1,\"recetteId\":2,\"commentaire\":null}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.commentaire").doesNotExist())
                .andExpect(jsonPath("$.etoiles").value(4));
        mvc.perform(patch("/api/v1/recette-tags/1/2/").contentType(APPLICATION_JSON)
                .content("{\"recetteId\":1,\"tagId\":2,\"id\":999}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.recetteId").value(1))
                .andExpect(jsonPath("$.tagId").value(2)).andExpect(jsonPath("$.id").doesNotExist());
    }

    @Test
    void deleteRemainsATechnicalPhysicalDeletion() throws Exception {
        mvc.perform(delete("/api/v1/recettes/1/")).andExpect(status().isNoContent());
        assertFalse(stores.forType(RecetteService.class).containsKey(1L));
    }

    @Test
    void openApiPublishesDistinctReadWriteAndPartialContracts() throws Exception {
        String content = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var document = JsonMapper.builder().build().readTree(content);
        var paths = document.path("paths");
        assertEquals(22, paths.size());
        paths.propertyNames().forEach(path -> assertTrue(path.endsWith("/"), path));
        for (String resource : new String[]{"recettes", "personnes", "images", "ingredients", "etapes",
                "ustensiles", "tags", "recette-tags", "avis", "consultations"}) {
            assertTrue(paths.has("/api/v1/" + resource + "/"), resource);
        }
        String[] resourceNames = {"recettes", "personnes", "images", "ingredients", "etapes", "ustensiles",
                "tags", "recette-tags", "avis", "consultations"};
        String[] dtoNames = {"Recette", "Personne", "Img", "Ingredient", "Etape", "Ustensile", "Tag",
                "RecetteTag", "Avis", "Consultation"};
        for (int i = 0; i < resourceNames.length; i++) {
            if (resourceNames[i].equals("tags")) {
                assertFalse(paths.path("/api/v1/tags/{id}/").has("patch"));
                assertFalse(paths.path("/api/v1/tags/{id}/").has("put"));
                assertFalse(paths.path("/api/v1/tags/{id}/").has("delete"));
                continue;
            }
            String suffix = i == 7 ? "{recetteId}/{tagId}/" : i >= 8 ? "{personneId}/{recetteId}/" : "{id}/";
            assertTrue(paths.path("/api/v1/" + resourceNames[i] + "/" + suffix).path("patch").path("requestBody")
                    .path("content").path("application/json").path("schema").path("$ref").asString()
                    .endsWith(dtoNames[i] + "ModificationDto"), resourceNames[i]);
        }
        assertTrue(paths.path("/api/v1/recettes/{id}/").has("put"));
        assertTrue(paths.path("/api/v1/recettes/{id}/").has("patch"));
        assertTrue(paths.path("/api/v1/personnes/").has("post"));
        var schemas = document.path("components").path("schemas");
        var request = schemas.path("RecetteEcritureDto").path("properties");
        var response = schemas.path("RecetteLectureDto").path("properties");
        assertTrue(request.has("titre"));
        assertFalse(request.has("datePublication"));
        assertTrue(request.path("id").path("readOnly").asBoolean());
        assertTrue(response.has("datePublication"));
        assertFalse(response.has("dateCreation"));
        assertFalse(response.has("dateModification"));
        assertTrue(response.has("id"));
        assertEquals(150, request.path("titre").path("maxLength").asInt());
        assertEquals(3, request.path("titre").path("minLength").asInt());
        assertEquals("3.1.0", document.path("openapi").asString());
        assertTrue(request.path("description").path("type").toString().contains("\"null\""));
        assertFalse(request.path("titre").path("type").toString().contains("\"null\""));
        assertEquals(1000, request.path("portions").path("maximum").asInt());
        assertFalse(schemas.path("RecetteModificationDto").has("required"));
        assertTrue(schemas.path("RecetteEcritureDto").path("required").toString().contains("titre"));
        for (String name : new String[]{"RecetteLectureDto", "RecetteEcritureDto", "RecetteModificationDto"}) {
            var title = schemas.path(name).path("properties").path("titre");
            assertEquals(3, title.path("minLength").asInt(), name);
            assertEquals(150, title.path("maxLength").asInt(), name);
            assertFalse(title.path("type").toString().contains("\"null\""), name);
        }
        String postSchema = paths.path("/api/v1/recettes/").path("post").path("requestBody")
                .path("content").path("application/json").path("schema").path("$ref").asString();
        String putSchema = paths.path("/api/v1/recettes/{id}/").path("put").path("requestBody")
                .path("content").path("application/json").path("schema").path("$ref").asString();
        assertTrue(postSchema.endsWith("RecetteEcritureDto"));
        assertEquals(postSchema, putSchema);
        assertFalse(schemas.path("PersonneLectureDto").path("properties").has("motDePasse"));
        assertFalse(schemas.path("PersonneLectureDto").path("properties").has("adresseMail"));
        assertTrue(schemas.path("PersonneInscriptionDto").path("required").toString().contains("motDePasse"));
        assertTrue(paths.path("/api/v1/recettes/{id}/").path("patch").path("requestBody")
                .path("content").path("application/json").path("schema").path("$ref").asString().endsWith("RecetteModificationDto"));
        assertTrue(paths.path("/api/v1/recettes/").path("post").path("responses").has("201"));
        assertTrue(paths.path("/api/v1/recettes/{id}/").path("delete").path("responses").has("204"));
        mvc.perform(get("/v3/api-docs.yaml")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    private Recette recipe() { return (Recette) stores.forType(RecetteService.class).get(1L); }

    static class Stores {
        private final cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper recetteMapper;

        Stores(cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper recetteMapper) { this.recetteMapper = recetteMapper; }

        final Map<Class<?>, Map<Object, Object>> data = new LinkedHashMap<>();
        final Map<Class<?>, Map<String, Integer>> calls = new LinkedHashMap<>();
        Map<Object, Object> forType(Class<?> type) { return data.computeIfAbsent(type, ignored -> new LinkedHashMap<>()); }

        @SuppressWarnings({"unchecked", "rawtypes"})
        <S> S service(Class<S> type) {
            return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
                var store = forType(type);
                if (!java.util.Set.of("toString", "hashCode", "equals").contains(method.getName())) {
                    calls.computeIfAbsent(type, ignored -> new LinkedHashMap<>()).merge(method.getName(), 1, Integer::sum);
                }
                return switch (method.getName()) {
                    case "toString" -> type.getSimpleName() + " without database";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "getById", "getDetail" -> {
                        Object entity = store.get(args[0]);
                        if (entity == null) throw new NotFoundException("Missing fixture");
                        yield method.getName().equals("getDetail") ? recetteMapper.toDto((Recette) entity) : entity;
                    }
                    case "findAll" -> new PageImpl<>(new ArrayList<>(store.values()), (Pageable) args[0], store.size());
                    case "createWith", "createComplete" -> {
                        var entity = (BasePersistable) ((Supplier<?>) args[0]).get();
                        if (entity.getId() == null) entity.setId(99L);
                        store.put(entity.getId(), entity);
                        yield method.getName().equals("createComplete") ? recetteMapper.toDto((Recette) entity) : entity;
                    }
                    case "updateWith", "updateComplete" -> {
                        Object entity = store.get(args[0]);
                        if (entity == null) throw new NotFoundException("Missing fixture");
                        ((Consumer<Object>) args[1]).accept(entity);
                        yield method.getName().equals("updateComplete") ? recetteMapper.toDto((Recette) entity) : entity;
                    }
                    case "deleteById" -> { store.remove(args[0]); yield null; }
                    default -> throw new UnsupportedOperationException(method.toString());
                };
            }));
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = {DataSourceAutoConfiguration.class, HibernateJpaAutoConfiguration.class,
            LiquibaseAutoConfiguration.class, SecurityAutoConfiguration.class, UserDetailsServiceAutoConfiguration.class})
    @ComponentScan(basePackageClasses = DtoMapperConfig.class,
            excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JpaEntityReferences.class))
    @Import({RecetteController.class, PersonneController.class, ImgController.class, IngredientController.class,
            EtapeController.class, UstensileController.class, TagController.class, RecetteTagController.class,
            AvisController.class, ConsultationController.class, GlobalExceptionHandler.class, VerificationCopieDemarrage.class,
            OpenApiConfiguration.class, InscriptionServiceImpl.class, PatchSupport.class})
    static class WebConfig {
        @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
        @Bean Stores stores(cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper mapper) { return new Stores(mapper); }
        @Bean RecetteService recettes(Stores stores) { return stores.service(RecetteService.class); }
        @Bean PersonneService personnes(Stores stores) { return stores.service(PersonneService.class); }
        @Bean ImgService images(Stores stores) { return stores.service(ImgService.class); }
        @Bean IngredientService ingredients(Stores stores) { return stores.service(IngredientService.class); }
        @Bean EtapeService etapes(Stores stores) { return stores.service(EtapeService.class); }
        @Bean UstensileService ustensiles(Stores stores) { return stores.service(UstensileService.class); }
        @Bean TagService tags(Stores stores) { return stores.service(TagService.class); }
        @Bean RecetteTagService recetteTags(Stores stores) { return stores.service(RecetteTagService.class); }
        @Bean AvisService avis(Stores stores) { return stores.service(AvisService.class); }
        @Bean ConsultationService consultations(Stores stores) { return stores.service(ConsultationService.class); }
        @Bean
        @SuppressWarnings("unchecked")
        EntityReferences references() {
            return new EntityReferences() {
                @Override public <T> T reference(Class<T> type, Long id) {
                    if (id == null) return null;
                    try {
                        T entity = type.getConstructor().newInstance();
                        ((BasePersistable<Long>) entity).setId(id);
                        return entity;
                    } catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
                }
            };
        }
    }
}
