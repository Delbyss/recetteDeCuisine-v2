package cdad.projet.recettecuisine.service.img;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.persistance.repositories.ImgRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;
import cdad.projet.recettecuisine.service.commons.exceptions.ConflictException;
import cdad.projet.recettecuisine.service.commons.exceptions.ContentTooLargeException;
import cdad.projet.recettecuisine.service.commons.exceptions.ForbiddenException;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import cdad.projet.recettecuisine.service.commons.exceptions.ServiceException;

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Images : je vois celles de ImgRepository.VISIBLE ; la liste est ma galerie (mes images et celles par défaut).
 * Seul le propriétaire supprime une image personnelle, et seulement si elle n'est plus utilisée (409) ;
 * une image par défaut ne se supprime pas (403). Pas de remplacement de fichier : on envoie une nouvelle image.
 */
@Service
public class ImgServiceImpl extends AbstractService<Img, Long, ImgRepository> implements ImgService {
    private final ImageProperties properties;
    private final ImageSanitizer sanitizer;
    private final LocalImageStorage stockage;

    public ImgServiceImpl(ImgRepository repository, CurrentPersonne currentPersonne, ImageProperties properties,
            ImageSanitizer sanitizer, LocalImageStorage stockage) {
        super(repository, currentPersonne);
        this.properties = properties;
        this.sanitizer = sanitizer;
        this.stockage = stockage;
    }

    @Override
    protected Optional<Img> findVisible(Long id, Long moi) { return repository.findVisible(id, moi); }

    @Override
    protected Page<Img> findAllVisible(Long moi, Pageable pageable) { return repository.findMesImages(moi, pageable); }

    /** Image par défaut : pas de propriétaire (sa suppression est refusée dans prepareDelete). */
    @Override
    protected Long proprietaire(Img img) { return img.getProprietaire() == null ? null : img.getProprietaire().getId(); }

    @Override
    @Transactional
    public Img envoyer(MultipartFile fichier) {
        var propre = sanitizer.nettoyer(lire(fichier));
        var img = new Img();
        img.setRole(RoleImage.PERSONNELLE);
        img.setProprietaire(currentPersonne.reference());
        img.setType(propre.type());
        img.setCleFichier(stockage.enregistrer(propre)); // effacé du disque si l'insertion échoue
        return create(img);
    }

    @Override
    @Transactional(readOnly = true)
    public Fichier lireFichier(Long id) {
        var img = getById(id); // 404 si je ne peux pas la voir
        return new Fichier(stockage.lire(img.getCleFichier()), img.getType());
    }

    @Override
    @Transactional(readOnly = true)
    public Fichier lireFichierParCle(String cle) {
        var img = repository.findByCleFichier(cle)
                .orElseThrow(() -> new NotFoundException("L'image demandée est introuvable."));
        return new Fichier(stockage.lire(img.getCleFichier()), img.getType());
    }

    @Override
    public void requireUtilisable(Img img) {
        if (img == null || img.getRole() == RoleImage.STANDARD) return;
        if (!Objects.equals(img.getProprietaire().getId(), currentPersonne.optionalId())) {
            throw new ForbiddenException("Vous ne pouvez utiliser que vos images ou une image par défaut.");
        }
    }

    @Override
    protected void prepareDelete(Img img) {
        if (img.getRole() == RoleImage.STANDARD) throw new ForbiddenException("Une image par défaut ne peut pas être supprimée.");
        if (img.isUtilisee()) {
            throw new ConflictException("Cette image est utilisée par une recette ou un profil : retirez-la avant de la supprimer.");
        }
        stockage.supprimerApresCommit(img.getCleFichier());
    }

    /** Limite de taille : la taille annoncée par le client ne suffit pas, on compte les octets réellement lus. */
    private byte[] lire(MultipartFile fichier) {
        if (fichier == null || fichier.isEmpty()) throw new BadRequestException("Un fichier image non vide est obligatoire.");
        long max = properties.maxSize().toBytes();
        if (fichier.getSize() > max) throw tropGrande();
        try (var input = fichier.getInputStream()) {
            byte[] octets = input.readNBytes((int) max + 1);
            if (octets.length > max) throw tropGrande();
            return octets;
        } catch (IOException error) {
            throw new ServiceException("Lecture du fichier envoyé impossible.", error);
        }
    }

    private ContentTooLargeException tropGrande() {
        return new ContentTooLargeException("L'image ne doit pas dépasser " + properties.maxSize().toMegabytes() + " Mo.");
    }
}
