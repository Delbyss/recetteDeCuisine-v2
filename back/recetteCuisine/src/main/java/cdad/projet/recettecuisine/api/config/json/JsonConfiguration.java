package cdad.projet.recettecuisine.api.config.json;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.module.SimpleModule;

/** Réglages de lecture du JSON reçu ; Spring Boot ajoute ce module au JsonMapper de l'application. */
@Configuration(proxyBeanMethods = false)
public class JsonConfiguration {

    @Bean
    JacksonModule nettoyageTextes() {
        return new SimpleModule("nettoyage-textes").addDeserializer(String.class, new TexteNettoye());
    }
}
