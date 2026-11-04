package cdad.projet.recettecuisine.service.img;

import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import cdad.projet.recettecuisine.service.commons.exceptions.ServiceException;
import cdad.projet.recettecuisine.service.img.ImageSanitizer.ImagePropre;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Fichiers des images dans un dossier privé (hors ressources statiques), sous un nom choisi par le serveur.
 * Le disque suit la transaction : fichier neuf effacé si elle échoue, fichier supprimé seulement après le commit.
 */
@Component
public class LocalImageStorage {
    private static final Logger LOG = LoggerFactory.getLogger(LocalImageStorage.class);
    private final Path dossier;

    public LocalImageStorage(ImageProperties properties) {
        this.dossier = properties.directory().toAbsolutePath().normalize();
    }

    /** Nouveau fichier au nom aléatoire ; effacé si la transaction en cours échoue. */
    public String enregistrer(ImagePropre image) {
        String cle = UUID.randomUUID() + "." + image.type().getExtension();
        ecrire(cle, image.octets(), StandardOpenOption.CREATE_NEW);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) { if (status == STATUS_ROLLED_BACK) effacer(cle); }
        });
        return cle;
    }

    /** Image par défaut : nom fixe, réécrite à chaque démarrage depuis les ressources. */
    public void enregistrerStandard(String cle, ImagePropre image) {
        ecrire(cle, image.octets(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    public byte[] lire(String cle) {
        try {
            return Files.readAllBytes(chemin(cle));
        } catch (NoSuchFileException error) {
            throw new NotFoundException("Le fichier de cette image est introuvable.");
        } catch (IOException error) {
            throw new ServiceException("Lecture du fichier image impossible.", error);
        }
    }

    /** La ligne en base part au commit ; le fichier seulement ensuite (rien n'est perdu si la suppression échoue). */
    public void supprimerApresCommit(String cle) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { effacer(cle); }
        });
    }

    private void ecrire(String cle, byte[] octets, StandardOpenOption... options) {
        try {
            Files.createDirectories(dossier);
            Files.write(chemin(cle), octets, options);
        } catch (IOException error) {
            throw new ServiceException("Enregistrement du fichier image impossible.", error);
        }
    }

    private void effacer(String cle) {
        try { Files.deleteIfExists(chemin(cle)); }
        catch (IOException | RuntimeException error) { LOG.warn("Fichier image {} non effacé.", cle, error); }
    }

    /** Toujours un fichier directement dans le dossier : une clé du style « ../x » est refusée. */
    private Path chemin(String cle) {
        Path chemin = dossier.resolve(cle == null ? "" : cle).normalize();
        if (cle == null || !dossier.equals(chemin.getParent())) throw new ServiceException("Clé de fichier image invalide : " + cle);
        return chemin;
    }
}
