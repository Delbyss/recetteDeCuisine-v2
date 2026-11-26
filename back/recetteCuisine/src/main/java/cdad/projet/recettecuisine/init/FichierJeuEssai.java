package cdad.projet.recettecuisine.init;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.multipart.MultipartFile;

/** Image du jeu d'essai (src/main/resources/jeu-essai/) présentée comme un fichier envoyé : même contrôle que l'API. */
record FichierJeuEssai(String nom, byte[] octets) implements MultipartFile {

    /** Vrai si ce fichier est dans le dossier du jeu d'essai (photo facultative d'une recette). */
    static boolean existe(String nom) {
        return new ClassPathResource("jeu-essai/" + nom).exists();
    }

    static FichierJeuEssai lire(String nom) {
        try {
            return new FichierJeuEssai(nom, new ClassPathResource("jeu-essai/" + nom).getContentAsByteArray());
        } catch (IOException error) {
            throw new IllegalStateException("Image du jeu d'essai introuvable : " + nom, error);
        }
    }

    @Override public String getName() { return "fichier"; }
    @Override public String getOriginalFilename() { return nom; }
    @Override public String getContentType() { return null; } // le type est reconnu à la signature, pas annoncé
    @Override public boolean isEmpty() { return octets.length == 0; }
    @Override public long getSize() { return octets.length; }
    @Override public byte[] getBytes() { return octets.clone(); }
    @Override public InputStream getInputStream() { return new ByteArrayInputStream(octets); }
    @Override public void transferTo(File destination) { throw new UnsupportedOperationException(); }
}
