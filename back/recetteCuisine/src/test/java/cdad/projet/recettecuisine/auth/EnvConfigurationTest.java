package cdad.projet.recettecuisine.auth;

import cdad.projet.recettecuisine.auth.config.AuthProperties;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import static org.junit.jupiter.api.Assertions.*;

/** Charge la vraie configuration sans démarrer Spring/JPA ni lire les variables privées du développeur. */
class EnvConfigurationTest {
    @TempDir Path directory;

    private StandardEnvironment environment() throws Exception {
        String key = Base64.getEncoder().encodeToString(new byte[32]);
        Path dotenv = directory.resolve(".env");
        Files.writeString(dotenv, "JWT_SECRET=" + key + "\n");
        Path bootstrap = directory.resolve("bootstrap.properties");
        Files.writeString(bootstrap, "spring.config.import=" + dotenv.toUri() + "[.properties]\n");
        var environment = new StandardEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().addFirst(new MapPropertySource("test-locations", Map.of(
                "spring.config.location", "classpath:/application.yaml",
                "spring.config.additional-location", bootstrap.toUri().toString())));
        return environment;
    }

    @Test
    void importsDotEnvAsPropertiesAndResolvesTheJwtSecretWithoutShellExport() throws Exception {
        var environment = environment();
        ConfigDataEnvironmentPostProcessor.applyTo(environment);
        var properties = Binder.get(environment).bind("app.auth", AuthProperties.class).get();
        assertEquals(Base64.getEncoder().encodeToString(new byte[32]), properties.jwtSecret());
        assertEquals(java.time.Duration.ofMinutes(15), properties.accessTtl());
    }

    @Test
    void anExternalOverrideStillTakesPrecedenceOverTheLocalFile() throws Exception {
        var environment = environment();
        String external = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        environment.getPropertySources().addFirst(new MapPropertySource("external-override", Map.of("JWT_SECRET", external)));
        ConfigDataEnvironmentPostProcessor.applyTo(environment);
        assertEquals(external, environment.getProperty("app.auth.jwt-secret"));
    }
}
