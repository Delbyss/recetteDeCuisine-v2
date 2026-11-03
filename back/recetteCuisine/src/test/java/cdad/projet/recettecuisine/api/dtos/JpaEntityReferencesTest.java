package cdad.projet.recettecuisine.api.dtos;

import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;
import cdad.projet.recettecuisine.api.mappers.commons.JpaEntityReferences;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import cdad.projet.recettecuisine.persistance.entities.Personne;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.Metamodel;
import java.lang.reflect.Proxy;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

import static org.junit.jupiter.api.Assertions.*;

/** Références simulées sans instrumentation JVM ni accès SQL. */
class JpaEntityReferencesTest {
    @Test
    void missingReferenceIsReportedBeforeCreatingAProxy() {
        var fixture = new Fixture();
        var error = assertThrows(NotFoundException.class, () -> fixture.references.reference(Personne.class, 42L));
        assertTrue(error.getMessage().contains("Personne"));
        assertTrue(error.getMessage().contains("42"));
        assertFalse(fixture.proxyRequested);
        assertEquals(42L, fixture.parameter);
    }

    @Test
    void existingReferenceReturnsTheProxyWithoutLoadingTheEntity() {
        var fixture = new Fixture();
        fixture.exists = true;
        assertSame(fixture.person, fixture.references.reference(Personne.class, 42L));
        assertTrue(fixture.proxyRequested);
        assertTrue(fixture.partialFlushPrevented);
    }

    @Test
    void nullAndInvalidIdsDoNotTouchTheDatabase() {
        var fixture = new Fixture();
        assertNull(fixture.references.reference(Personne.class, null));
        assertThrows(BadRequestException.class, () -> fixture.references.reference(Personne.class, 0L));
        assertThrows(BadRequestException.class, () -> fixture.references.reference(Personne.class, -1L));
        assertEquals(0, fixture.calls);
    }

    @Test
    void databaseFailureRemainsATechnicalFailure() {
        var fixture = new Fixture();
        fixture.failure = new DataAccessResourceFailureException("database unavailable");
        assertSame(fixture.failure, assertThrows(DataAccessResourceFailureException.class,
                () -> fixture.references.reference(Personne.class, 42L)));
    }

    private static class Fixture {
        boolean exists;
        boolean proxyRequested;
        boolean partialFlushPrevented;
        int calls;
        Object parameter;
        RuntimeException failure;
        final Personne person = new Personne();
        final JpaEntityReferences references;

        Fixture() {
            EntityType<?> entity = proxy(EntityType.class, (method, args) -> {
                assertEquals("getName", method);
                return "Personne";
            });
            Metamodel metamodel = proxy(Metamodel.class, (method, args) -> {
                assertEquals("entity", method);
                assertEquals(Personne.class, args[0]);
                return entity;
            });
            TypedQuery<?> query = proxy(TypedQuery.class, (method, args) -> {
                switch (method) {
                    case "setFlushMode" -> {
                        assertEquals(FlushModeType.COMMIT, args[0]);
                        partialFlushPrevented = true;
                    }
                    case "setParameter" -> {
                        assertEquals("id", args[0]);
                        parameter = args[1];
                    }
                    case "setMaxResults" -> assertEquals(1, args[0]);
                    case "getResultList" -> {
                        if (failure != null) throw failure;
                        return exists ? List.of(1) : List.of();
                    }
                    default -> throw new AssertionError("Appel non prévu : " + method);
                }
                return SELF;
            });
            var manager = proxy(EntityManager.class, (method, args) -> {
                calls++;
                return switch (method) {
                    case "getMetamodel" -> metamodel;
                    case "createQuery" -> {
                        assertEquals("select 1 from Personne e where e.id = :id", args[0]);
                        assertEquals(Integer.class, args[1]);
                        yield query;
                    }
                    case "getReference" -> {
                        assertEquals(Personne.class, args[0]);
                        assertEquals(parameter, args[1]);
                        proxyRequested = true;
                        yield person;
                    }
                    default -> throw new AssertionError("Chargement ou appel non prévu : " + method);
                };
            });
            references = new JpaEntityReferences(manager);
        }
    }

    private static final Object SELF = new Object();
    private interface Invocation { Object call(String method, Object[] args); }

    private static <T> T proxy(Class<T> type, Invocation invocation) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            Object result = invocation.call(method.getName(), args);
            return result == SELF ? proxy : result;
        }));
    }
}
