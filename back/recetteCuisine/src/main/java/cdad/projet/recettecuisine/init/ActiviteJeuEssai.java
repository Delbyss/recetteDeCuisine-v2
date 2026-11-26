package cdad.projet.recettecuisine.init;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

/**
 * Données de l'activité générée du jeu d'essai (src/main/resources/jeu-essai/activite.json) : les personnes de la
 * foule, les textes de commentaires et les textes d'avis par nombre d'étoiles. Le code tire au hasard dedans.
 */
record ActiviteJeuEssai(List<String> personnes, List<String> commentaires, Map<Integer, List<String>> avis) {

    static ActiviteJeuEssai lire() {
        try (var flux = new ClassPathResource("jeu-essai/activite.json").getInputStream()) {
            return JsonMapper.builder().build().readValue(flux, ActiviteJeuEssai.class);
        } catch (IOException erreur) {
            throw new IllegalStateException("Données du jeu d'essai illisibles : activite.json", erreur);
        }
    }
}
