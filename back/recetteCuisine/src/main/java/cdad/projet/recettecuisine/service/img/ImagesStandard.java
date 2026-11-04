package cdad.projet.recettecuisine.service.img;

import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.persistance.repositories.ImgRepository;
import cdad.projet.recettecuisine.service.commons.exceptions.ServiceException;

import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Images par défaut fournies par le back : chaque fichier de src/main/resources/images/standard/ devient,
 * au démarrage, une image STANDARD visible par tous (ajouter un fichier suffit). Même contrôle que les envois.
 */
@Component
public class ImagesStandard {
    private static final Logger LOG = LoggerFactory.getLogger(ImagesStandard.class);
    private static final String DOSSIER = "classpath:images/standard/*";

    private final ImgRepository images;
    private final ImageSanitizer sanitizer;
    private final LocalImageStorage stockage;

    public ImagesStandard(ImgRepository images, ImageSanitizer sanitizer, LocalImageStorage stockage) {
        this.images = images;
        this.sanitizer = sanitizer;
        this.stockage = stockage;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void charger() {
        try {
            for (var ressource : new PathMatchingResourcePatternResolver().getResources(DOSSIER)) {
                String nom = ressource.getFilename();
                if (nom == null || !nom.matches("[a-z0-9_-]{1,20}\\.[a-z]{3,4}")) {
                    LOG.warn("Image par défaut ignorée (nom attendu : minuscules, chiffres, _ ou -) : {}", nom);
                    continue;
                }
                var propre = sanitizer.nettoyer(ressource.getContentAsByteArray());
                String cle = "standard-" + nom.substring(0, nom.lastIndexOf('.')) + "." + propre.type().getExtension();
                stockage.enregistrerStandard(cle, propre);
                if (images.findByCleFichier(cle).isEmpty()) {
                    var img = new Img();
                    img.setRole(RoleImage.STANDARD);
                    img.setType(propre.type());
                    img.setCleFichier(cle);
                    images.save(img);
                }
            }
        } catch (IOException error) {
            throw new ServiceException("Lecture des images par défaut impossible.", error);
        }
    }
}
