package cdad.projet.recettecuisine.api.config;

import cdad.projet.recettecuisine.api.dtos.commons.SuiviPresenceChamps;

import jakarta.validation.Path;
import jakarta.validation.TraversableResolver;
import java.lang.annotation.ElementType;
import org.springframework.boot.validation.autoconfigure.ValidationConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Réglage de Bean Validation (celui de {@code @Valid}) : dans un DTO {@link SuiviPresenceChamps},
 * seuls les champs envoyés sont vérifiés. Un champ absent d'un PATCH n'est donc pas « obligatoire manquant » ;
 * un champ envoyé à {@code null} reste vérifié (ex. titre {@code null} → 400).
 * Tous les autres objets sont vérifiés comme avant (règle par défaut, JPA comprise).
 */
@Configuration(proxyBeanMethods = false)
public class ValidationConfiguration {

    @Bean
    ValidationConfigurationCustomizer validationChampsEnvoyes() {
        return configuration -> configuration.traversableResolver(
                new ChampsEnvoyesSeulement(configuration.getDefaultTraversableResolver()));
    }

    /** {@link TraversableResolver} : l'interface prévue par Bean Validation pour dire « vérifier ce champ ou non ». */
    private record ChampsEnvoyesSeulement(TraversableResolver parDefaut) implements TraversableResolver {

        @Override
        public boolean isReachable(Object objet, Path.Node champ, Class<?> racine, Path chemin, ElementType type) {
            return envoye(objet, champ) && parDefaut.isReachable(objet, champ, racine, chemin, type);
        }

        @Override
        public boolean isCascadable(Object objet, Path.Node champ, Class<?> racine, Path chemin, ElementType type) {
            return envoye(objet, champ) && parDefaut.isCascadable(objet, champ, racine, chemin, type);
        }

        private static boolean envoye(Object objet, Path.Node champ) {
            return !(objet instanceof SuiviPresenceChamps suivi) || suivi.estEnvoye(champ.getName());
        }
    }
}
