package cdad.projet.recettecuisine.service.img;

import cdad.projet.recettecuisine.persistance.enums.TypeImage;
import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;
import cdad.projet.recettecuisine.service.commons.exceptions.ServiceException;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Ne garde jamais les octets reçus : format reconnu par sa signature (TypeImage), dimensions bornées,
 * pixels recopiés dans une image neuve puis réencodés. Il ne reste ni EXIF (position GPS d'une photo),
 * ni commentaire, ni contenu caché ajouté au fichier. Ce n'est pas un antivirus.
 */
@Component
@EnableConfigurationProperties(ImageProperties.class)
public class ImageSanitizer {
    private final ImageProperties properties;

    public ImageSanitizer(ImageProperties properties) { this.properties = properties; }

    public record ImagePropre(byte[] octets, TypeImage type) {}

    public ImagePropre nettoyer(byte[] octets) {
        TypeImage type = TypeImage.detecter(octets).orElseThrow(ImageSanitizer::invalide);
        ImageReader reader = null;
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(octets))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalide();
            reader = readers.next();
            if (!reader.getFormatName().equalsIgnoreCase(type.name())) throw invalide();
            reader.setInput(input, true, true); // métadonnées d'origine ni lues ni recopiées
            int largeur = reader.getWidth(0);
            int hauteur = reader.getHeight(0);
            // Avant de décoder : un petit fichier peut cacher une image géante qui remplirait la mémoire.
            if (largeur > properties.maxDimension() || hauteur > properties.maxDimension()
                    || (long) largeur * hauteur > properties.maxPixels()) {
                throw new BadRequestException("Les dimensions de l'image dépassent les limites autorisées ("
                        + properties.maxDimension() + " pixels de côté).");
            }
            BufferedImage lue = reader.read(0);
            var propre = new BufferedImage(largeur, hauteur,
                    type.hasTransparence() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
            var dessin = propre.createGraphics();
            try { dessin.drawImage(lue, 0, 0, null); } finally { dessin.dispose(); }
            return new ImagePropre(encoder(propre, type), type);
        } catch (IOException error) {
            throw invalide();
        } finally {
            if (reader != null) reader.dispose();
        }
    }

    private static byte[] encoder(BufferedImage image, TypeImage type) {
        var octets = new ByteArrayOutputStream();
        try (var output = new MemoryCacheImageOutputStream(octets)) {
            if (!ImageIO.write(image, type.getExtension(), output)) throw new ServiceException("Encodeur " + type + " indisponible.");
        } catch (IOException error) {
            throw new ServiceException("Réencodage de l'image impossible.", error);
        }
        return octets.toByteArray();
    }

    private static BadRequestException invalide() {
        return new BadRequestException("Le fichier doit être une image valide de type "
                + Arrays.toString(TypeImage.values()) + ".");
    }
}
