package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.persistance.repositories.associations.AvisRepository;
import cdad.projet.recettecuisine.service.associations.AvisService;
import cdad.projet.recettecuisine.service.associations.AvisServiceImpl;
import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;
import cdad.projet.recettecuisine.persistance.commons.BasePersistable;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.persistance.repositories.associations.ConsultationRepository;
import cdad.projet.recettecuisine.service.associations.ConsultationService;
import cdad.projet.recettecuisine.service.associations.ConsultationServiceImpl;
import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.repositories.recette.EtapeRepository;
import cdad.projet.recettecuisine.service.recette.EtapeService;
import cdad.projet.recettecuisine.service.recette.EtapeServiceImpl;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.repositories.ImgRepository;
import cdad.projet.recettecuisine.service.img.ImgService;
import cdad.projet.recettecuisine.service.img.ImgServiceImpl;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.persistance.repositories.recette.IngredientRepository;
import cdad.projet.recettecuisine.service.recette.IngredientService;
import cdad.projet.recettecuisine.service.recette.IngredientServiceImpl;
import cdad.projet.recettecuisine.service.img.LocalImageStorage;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.service.recette.RecetteContenuUpdater;
import cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper;
import cdad.projet.recettecuisine.service.recette.RecettePublication;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;
import cdad.projet.recettecuisine.service.recette.RecetteService;
import cdad.projet.recettecuisine.service.recette.RecetteServiceImpl;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.persistance.repositories.associations.RecetteTagRepository;
import cdad.projet.recettecuisine.service.associations.RecetteTagService;
import cdad.projet.recettecuisine.service.associations.RecetteTagServiceImpl;
import cdad.projet.recettecuisine.service.commons.Service;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.persistance.repositories.recette.TagRepository;
import cdad.projet.recettecuisine.service.recette.TagService;
import cdad.projet.recettecuisine.service.recette.TagServiceImpl;
import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import cdad.projet.recettecuisine.persistance.repositories.recette.UstensileRepository;
import cdad.projet.recettecuisine.service.recette.UstensileService;
import cdad.projet.recettecuisine.service.recette.UstensileServiceImpl;

import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.ResolvableType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.mockito.Mockito.*;

import static org.junit.jupiter.api.Assertions.*;

/** Repositories simulés : ni contexte Boot ni connexion JDBC. */
class CrudServicesTest {
    record Binding(Class<?> entity, Class<?> id, Class<?> repository, Class<?> service, Class<?> implementation) {}

    static Stream<Binding> bindings() {
        return Stream.of(
                new Binding(Personne.class, Long.class, PersonneRepository.class, PersonneService.class, PersonneServiceImpl.class),
                new Binding(Recette.class, Long.class, RecetteRepository.class, RecetteService.class, RecetteServiceImpl.class),
                new Binding(Img.class, Long.class, ImgRepository.class, ImgService.class, ImgServiceImpl.class),
                new Binding(Ingredient.class, Long.class, IngredientRepository.class, IngredientService.class, IngredientServiceImpl.class),
                new Binding(Etape.class, Long.class, EtapeRepository.class, EtapeService.class, EtapeServiceImpl.class),
                new Binding(Ustensile.class, Long.class, UstensileRepository.class, UstensileService.class, UstensileServiceImpl.class),
                new Binding(Tag.class, Long.class, TagRepository.class, TagService.class, TagServiceImpl.class),
                new Binding(RecetteTag.class, CompositeId2Long.class, RecetteTagRepository.class, RecetteTagService.class, RecetteTagServiceImpl.class),
                new Binding(Avis.class, CompositeId2Long.class, AvisRepository.class, AvisService.class, AvisServiceImpl.class),
                new Binding(Consultation.class, CompositeId2Long.class, ConsultationRepository.class, ConsultationService.class, ConsultationServiceImpl.class));
    }

    @ParameterizedTest
    @MethodSource("bindings")
    @SuppressWarnings({"rawtypes", "unchecked"})
    void eachServiceUsesItsEntityAndIdType(Binding binding) throws Exception {
        var repositoryType = ResolvableType.forClass(binding.repository()).as(BaseRepository.class);
        assertEquals(binding.entity(), repositoryType.getGeneric(0).resolve());
        assertEquals(binding.id(), repositoryType.getGeneric(1).resolve());
        var serviceType = ResolvableType.forClass(binding.service()).as(cdad.projet.recettecuisine.service.commons.Service.class);
        assertEquals(binding.entity(), serviceType.getGeneric(0).resolve());
        assertEquals(binding.id(), serviceType.getGeneric(1).resolve());
        var spy = new RepositorySpy();
        Object repository = repository(binding.repository(), spy);
        var constructor = binding.implementation().getConstructors()[0];
        Object[] args = java.util.Arrays.stream(constructor.getParameterTypes())
                .map(type -> type == binding.repository() ? repository : mock(type)).toArray();
        var service = (cdad.projet.recettecuisine.service.commons.Service) constructor.newInstance(args);
        var entity = (BasePersistable) binding.entity().getConstructor().newInstance();
        // Une création d'association doit accepter l'ID vide : @MapsId le remplit plus tard.
        // Les règles de sécurité sont simulées ici ; les vrais droits ont leurs propres tests.
        entity = (BasePersistable) service.create(entity);
        assertNotNull(entity);
        Object id = binding.id() == Long.class ? 42L : compositeId();
        entity.setId((java.io.Serializable) id);
        spy.entity = entity;
        assertSame(entity, service.update(entity));
        assertEquals(Optional.of(entity), service.findById(id));
        assertSame(entity, service.getById(id));
        assertTrue(service.existsById(id));
        assertEquals(1L, service.count());
        var pageable = PageRequest.of(0, 20);
        assertEquals(Page.empty(pageable), service.findAll(pageable));
        service.deleteById(id);
        assertSame(entity, spy.deleted);
        spy.deleted = null;
        service.delete(entity);
        assertSame(entity, spy.deleted);
        assertSame(id, spy.lastId);
    }

    @Test
    void missingOrIncompleteIdsAreRejectedBeforeRepositoryAccess() {
        var spy = new RepositorySpy();
        var service = new RecetteTagServiceImpl(repository(RecetteTagRepository.class, spy), mock(ResourcePermissions.class), mock(RecettePublication.class));
        var entity = new RecetteTag();
        assertThrows(BadRequestException.class, () -> service.update(entity));
        assertThrows(BadRequestException.class, () -> service.findById(null));
        var partial = new CompositeId2Long();
        partial.setCle1(1L);
        assertThrows(BadRequestException.class, () -> service.findById(partial));
        assertThrows(BadRequestException.class, () -> service.getById(partial));
        assertThrows(BadRequestException.class, () -> service.existsById(partial));
        assertThrows(BadRequestException.class, () -> service.deleteById(partial));
        assertThrows(BadRequestException.class, () -> service.delete(entity));
        assertEquals(0, spy.calls);
    }

    @Test
    void absenceAndTechnicalFailuresStayDistinct() {
        var spy = new RepositorySpy();
        var service = new TagServiceImpl(repository(TagRepository.class, spy), mock(ResourcePermissions.class));
        assertEquals(Optional.empty(), service.findById(42L));
        assertThrows(NotFoundException.class, () -> service.getById(42L));
        var tag = new Tag();
        tag.setId(42L);
        assertThrows(NotFoundException.class, () -> service.update(tag));
        assertThrows(NotFoundException.class, () -> service.deleteById(42L));
        var failure = new IllegalStateException("technical failure");
        spy.failure = failure;
        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.findById(42L)));
    }

    @Test
    void assemblyAndMutationRunInsideTheWriteTransaction() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(TransactionConfig.class);
            bindings().forEach(binding -> register(context, binding));
            context.refresh();
            var service = context.getBean(RecetteService.class);
            var created = service.createWith(() -> {
                assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
                assertFalse(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
                return new Recette();
            });
            created.setId(42L);
            context.getBean(RepositorySpy.class).entity = created;
            var changed = service.updateWith(42L, entity -> {
                assertSame(created, entity);
                assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
                assertFalse(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
                entity.setTitre("nouveau");
            });
            assertSame(created, changed);
            assertEquals("nouveau", changed.getTitre());
        }
    }

    @Test
    void springWiresAllServicesAndAppliesInheritedTransactions() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(TransactionConfig.class);
            bindings().forEach(binding -> register(context, binding));
            context.refresh();
            bindings().forEach(binding -> assertNotNull(context.getBean(binding.service())));
            var tagService = context.getBean(TagService.class);
            tagService.findById(42L);
            var spy = context.getBean(RepositorySpy.class);
            assertTrue(spy.transactionActive);
            assertTrue(spy.readOnly);
            tagService.create(new Tag());
            assertTrue(spy.transactionActive);
            assertFalse(spy.readOnly);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void register(AnnotationConfigApplicationContext context, Binding binding) {
        context.registerBean((Class) binding.repository(), () -> repository(binding.repository(), context.getBean(RepositorySpy.class)));
        context.register(binding.implementation());
    }

    private static CompositeId2Long compositeId() {
        var id = new CompositeId2Long();
        id.setCle1(12L);
        id.setCle2(34L);
        return id;
    }

    private static <R> R repository(Class<R> type, RepositorySpy spy) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> type.getSimpleName() + " test proxy";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.toString());
                };
            }
            spy.calls++;
            spy.transactionActive = TransactionSynchronizationManager.isActualTransactionActive();
            spy.readOnly = TransactionSynchronizationManager.isCurrentTransactionReadOnly();
            if (spy.failure != null) throw spy.failure;
            return switch (method.getName()) {
                case "save" -> args[0];
                case "findById" -> { spy.lastId = args[0]; yield Optional.ofNullable(spy.entity); }
                case "existsById" -> { spy.lastId = args[0]; yield spy.entity != null; }
                case "findAll", "findVisible", "findAllByPersonne_Id" -> Page.empty((org.springframework.data.domain.Pageable) args[args.length - 1]);
                case "findByNom" -> Optional.empty();
                case "existsByAdresseMail", "existsByAdresseMailAndIdNot", "isReferenced", "isOrderTaken" -> false;
                case "count", "countByPersonne_Id", "countVisible" -> 1L;
                case "delete" -> { spy.deleted = args[0]; yield null; }
                case "flush" -> null;
                default -> throw new UnsupportedOperationException(method.toString());
            };
        }));
    }

    static class RepositorySpy {
        Object entity;
        Object deleted;
        Object lastId;
        int calls;
        boolean transactionActive;
        boolean readOnly;
        RuntimeException failure;
    }

    @Configuration(proxyBeanMethods = false)
    @EnableTransactionManagement
    static class TransactionConfig {
        @Bean
        RepositorySpy spy() { return new RepositorySpy(); }

        @Bean ResourcePermissions permissions() { return mock(ResourcePermissions.class); }
        @Bean CurrentPersonne current() { return mock(CurrentPersonne.class); }
        @Bean RecetteMapper recetteMapper() { return mock(RecetteMapper.class); }
        @Bean RecetteContenuUpdater recetteContenuUpdater() { return mock(RecetteContenuUpdater.class); }
        @Bean RecettePublication recettePublication() { return mock(RecettePublication.class); }
        @Bean cdad.projet.recettecuisine.service.img.LocalImageStorage storage() { return mock(cdad.projet.recettecuisine.service.img.LocalImageStorage.class); }

        @Bean
        AbstractPlatformTransactionManager transactionManager() {
            return new AbstractPlatformTransactionManager() {
                @Override
                protected Object doGetTransaction() { return new Object(); }

                @Override
                protected void doBegin(Object transaction, TransactionDefinition definition) {}

                @Override
                protected void doCommit(DefaultTransactionStatus status) {}

                @Override
                protected void doRollback(DefaultTransactionStatus status) {}
            };
        }
    }
}
