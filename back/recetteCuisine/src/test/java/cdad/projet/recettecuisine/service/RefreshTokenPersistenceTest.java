package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.auth.MutableAuthClock;
import cdad.projet.recettecuisine.auth.config.AuthProperties;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.repositories.ImgRepository;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;
import cdad.projet.recettecuisine.auth.refresh.RefreshToken;
import cdad.projet.recettecuisine.auth.refresh.RefreshTokenRepository;
import cdad.projet.recettecuisine.auth.refresh.RefreshTokenService;
import cdad.projet.recettecuisine.auth.refresh.RefreshTokenServiceImpl;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;

import jakarta.persistence.EntityManagerFactory;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;

/** Vraies transactions, flush, commits et verrous sur une base H2 mémoire explicitement isolée.
 * Aucune connexion au PostgreSQL de l'application ; ce test ne prouve pas ses détails de concurrence.
 */
@SpringJUnitConfig(RefreshTokenPersistenceTest.Config.class)
class RefreshTokenPersistenceTest {
    @Autowired RefreshTokenService service;
    @Autowired RefreshTokenRepository tokens;
    @Autowired PersonneRepository personnes;
    @Autowired ImgRepository images;
    @Autowired MutableAuthClock clock;
    @Autowired PlatformTransactionManager transactions;
    private Personne personne;

    @BeforeEach
    void createAccount() {
        clock.set(Instant.parse("2026-10-21T12:00:00Z"));
        personne = tx(() -> {
            var image = new Img(); image.setRole(RoleImage.STANDARD);
            images.save(image);
            var p = new Personne(); p.setPseudo("Test"); p.setAdresseMail(UUID.randomUUID() + "@example.com");
            p.setMotDePasse("hachage-de-test-non-utilise-pour-connexion"); p.setImg(image);
            return personnes.saveAndFlush(p);
        });
    }

    private <T> T tx(Supplier<T> work) { return new TransactionTemplate(transactions).execute(status -> work.get()); }

    @Test
    void storesOnlyHashesAndRotatesWithinTheSameFamilyWithSlidingExpiration() {
        var first = service.createToken(personne.getId());
        assertEquals(43, first.rawToken().length());
        var stored = tokens.findAll().stream().filter(t -> t.getPersonne().getId().equals(personne.getId())).findFirst().orElseThrow();
        assertEquals(64, stored.getTokenHash().length());
        assertNotEquals(first.rawToken(), stored.getTokenHash());
        assertFalse(stored.toString().contains(stored.getTokenHash()));
        clock.set(clock.instant().plus(Duration.ofDays(6)));
        var next = service.rotate(first.rawToken());
        assertNotEquals(first.rawToken(), next.rawToken());
        var family = tokens.findAll().stream().filter(t -> t.getFamily().equals(stored.getFamily())).toList();
        assertEquals(2, family.size());
        assertEquals(1, family.stream().filter(t -> !t.isRevoked()).count());
        assertEquals(clock.instant().plus(Duration.ofDays(7)), family.stream().filter(t -> !t.isRevoked()).findFirst().orElseThrow().getExpiresAt());
    }

    @Test
    void replayRevocationReallyCommitsDespiteTheAuthenticationException() {
        var first = service.createToken(personne.getId());
        var otherDevice = service.createToken(personne.getId());
        var second = service.rotate(first.rawToken());
        assertThrows(RefreshTokenService.RejectedRefreshToken.class, () -> service.rotate(first.rawToken()));
        // Appel suivant = nouvelle transaction : une révocation rollbackée laisserait ce jeton fonctionner.
        assertThrows(RefreshTokenService.RejectedRefreshToken.class, () -> service.rotate(second.rawToken()));
        assertDoesNotThrow(() -> service.rotate(otherDevice.rawToken())); // seule la famille touchée est révoquée.
    }

    @Test
    void expiredArchivedAndUnknownTokensAreRejectedAndLogoutRevokesTheFamily() {
        var first = service.createToken(personne.getId());
        clock.set(clock.instant().plus(Duration.ofDays(7)));
        assertThrows(RefreshTokenService.RejectedRefreshToken.class, () -> service.rotate(first.rawToken()));
        var fresh = service.createToken(personne.getId());
        tx(() -> { var p = personnes.findById(personne.getId()).orElseThrow(); p.setArchive(true); return personnes.save(p); });
        assertThrows(RefreshTokenService.RejectedRefreshToken.class, () -> service.rotate(fresh.rawToken()));
        assertThrows(RefreshTokenService.RejectedRefreshToken.class, () -> service.createToken(personne.getId()));
        assertThrows(RefreshTokenService.RejectedRefreshToken.class, () -> service.rotate("A".repeat(43)));
        assertThrows(RefreshTokenService.RejectedRefreshToken.class, () -> service.rotate(null));
        assertDoesNotThrow(() -> service.revokeFamily(null));
    }

    @Test
    void logoutWithAnOldGenerationRevokesItsSuccessorsAndAccountDeletionCascades() {
        var first = service.createToken(personne.getId());
        var next = service.rotate(first.rawToken());
        service.revokeFamily(first.rawToken());
        assertThrows(RefreshTokenService.RejectedRefreshToken.class, () -> service.rotate(next.rawToken()));
        tx(() -> { personnes.deleteById(personne.getId()); personnes.flush(); return null; });
        assertTrue(tokens.findAll().stream().noneMatch(t -> t.getPersonne().getId().equals(personne.getId())));
    }

    @Test
    void simultaneousRefreshesCannotLeaveTwoActiveBranches() throws Exception {
        var first = service.createToken(personne.getId());
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var attempt = (java.util.concurrent.Callable<RefreshTokenService.IssuedToken>) () -> {
                if (!start.await(5, TimeUnit.SECONDS)) throw new AssertionError("Démarrage concurrent non reçu.");
                try { return service.rotate(first.rawToken()); }
                catch (RefreshTokenService.RejectedRefreshToken expected) { return null; }
            };
            var a = pool.submit(attempt);
            var b = pool.submit(attempt);
            start.countDown();
            var left = a.get(10, TimeUnit.SECONDS);
            var right = b.get(10, TimeUnit.SECONDS);
            assertNotEquals(left == null, right == null, "Un seul renouvellement doit réussir.");
            var issued = left == null ? right : left;
            assertThrows(RefreshTokenService.RejectedRefreshToken.class, () -> service.rotate(issued.rawToken()));
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableTransactionManagement
    @EnableJpaRepositories(basePackageClasses = {PersonneRepository.class, RefreshTokenRepository.class})
    @Import(RefreshTokenServiceImpl.class)
    static class Config {
        @Bean DataSource dataSource() {
            return new DriverManagerDataSource("jdbc:h2:mem:refresh_auth_tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000", "sa", "");
        }
        @Bean LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
            var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(dataSource);
            factory.setPackagesToScan(Personne.class.getPackageName(), RefreshToken.class.getPackageName());
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
            return factory;
        }
        @Bean PlatformTransactionManager transactionManager(EntityManagerFactory factory) { return new JpaTransactionManager(factory); }
        @Bean MutableAuthClock clock() { return new MutableAuthClock(); }
        @Bean AuthProperties properties() { return new AuthProperties("test-no-jwt-in-this-context", Duration.ofMinutes(15), Duration.ofDays(7), false); }
    }
}
