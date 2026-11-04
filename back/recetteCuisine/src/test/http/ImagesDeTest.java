import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import javax.imageio.ImageIO;

/** Fichiers d'images du scénario HTTP, générés dans le dossier donné : java ImagesDeTest.java <dossier>. */
public class ImagesDeTest {
    public static void main(String[] args) throws Exception {
        File dossier = new File(args[0]);
        var petite = new BufferedImage(64, 48, BufferedImage.TYPE_INT_RGB);
        var dessin = petite.createGraphics();
        dessin.setColor(Color.ORANGE);
        dessin.fillRect(0, 0, 64, 48);
        dessin.dispose();
        ImageIO.write(petite, "png", new File(dossier, "petite.png"));
        ImageIO.write(petite, "jpg", new File(dossier, "petite.jpg"));
        ImageIO.write(new BufferedImage(5000, 10, BufferedImage.TYPE_INT_RGB), "png", new File(dossier, "trop-large.png"));
        ecrire(new File(dossier, "faux.png"), "ceci n'est pas une image".getBytes());
        ecrire(new File(dossier, "lourde.png"), new byte[(int) (5.5 * 1024 * 1024)]); // au-dessus de la limite du service
        ecrire(new File(dossier, "enorme.png"), new byte[8 * 1024 * 1024]);           // au-dessus de la limite de Spring
    }

    private static void ecrire(File fichier, byte[] octets) throws Exception {
        try (var sortie = new FileOutputStream(fichier)) { sortie.write(octets); }
    }
}
