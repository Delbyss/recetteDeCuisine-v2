package cdad.projet.recettecuisine.api.config;

import cdad.projet.recettecuisine.api.jackson.SuiviPresenceChampsJackson;
import cdad.projet.recettecuisine.api.jackson.TexteNettoye;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.module.SimpleModule;

/** Réglages de lecture du JSON reçu ; Spring Boot ajoute ces modules au JsonMapper de l'application. */
@Configuration(proxyBeanMethods = false)
public class JsonConfiguration {

    @Bean
    JacksonModule nettoyageTextes() {
        return new SimpleModule("nettoyage-textes").addDeserializer(String.class, new TexteNettoye());
    }

    /** PATCH : liste des champs envoyés dans les DTO {@code SuiviPresenceChamps}. */
    @Bean
    JacksonModule suiviPresenceChamps() {
        return new SimpleModule("suivi-presence-champs").setDeserializerModifier(new SuiviPresenceChampsJackson());
    }
}
