package cdad.projet.recettecuisine.service.img;

import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.enums.TypeImage;
import cdad.projet.recettecuisine.service.commons.Service;

import org.springframework.web.multipart.MultipartFile;

public interface ImgService extends Service<Img, Long> {
    record Fichier(byte[] octets, TypeImage type) {}

    /** Nouvelle image personnelle de la personne connectée (taille, format et contenu contrôlés). */
    Img envoyer(MultipartFile fichier);

    /** Octets d'une image que je peux voir : même règle que pour ses informations. */
    Fichier lireFichier(Long id);

    /**
     * Octets d'une image par la clé de son fichier, sans connexion (balise <img>). La clé, aléatoire et impossible
     * à deviner, tient lieu de droit : seul qui a pu lire la recette ou le profil la connaît. 404 si elle n'existe pas.
     */
    Fichier lireFichierParCle(String cle);

    /** 403 si l'image n'est ni à moi ni une image par défaut : avant de l'attacher à une recette ou un profil. */
    void requireUtilisable(Img img);
}
