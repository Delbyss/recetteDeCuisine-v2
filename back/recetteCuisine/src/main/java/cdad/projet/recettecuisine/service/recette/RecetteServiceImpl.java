package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.persistance.repositories.associations.AvisRepository;
import cdad.projet.recettecuisine.persistance.repositories.associations.RecetteTagRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.img.ImgService;
import cdad.projet.recettecuisine.service.commons.exceptions.ConflictException;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CRUD simple de la recette. L'auteur est la personne connectée (le DTO n'a pas de champ auteur).
 * Droits : je vois les recettes publiques et les miennes ; je ne modifie et ne supprime que les miennes.
 * Dès le premier avis, le contenu est figé (seul l'état peut changer) ; la suppression reste possible.
 * Pas encore repris : gel du contenu publié, archivage au lieu de la suppression, contenu imbriqué (voir rapport).
 */
@Service
public class RecetteServiceImpl extends AbstractService<Recette, Long, RecetteRepository> implements RecetteService {
    private static final String CONTENU_FIGE = "Cette recette a déjà reçu un avis : son contenu ne peut plus être modifié.";

    private final AvisRepository avis;
    private final RecetteTagRepository recetteTags;
    private final TagService tags;
    private final ImgService images;
    private final Clock clock;

    public RecetteServiceImpl(RecetteRepository repository, CurrentPersonne currentPersonne, AvisRepository avis,
            RecetteTagRepository recetteTags, TagService tags, ImgService images, Clock clock) {
        super(repository, currentPersonne);
        this.avis = avis;
        this.recetteTags = recetteTags;
        this.tags = tags;
        this.images = images;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Recette createWith(Supplier<Recette> assembler, Contenu contenu) {
        var recette = createWith(() -> {
            var nouvelle = assembler.get();
            ajouter(nouvelle, contenu);
            return nouvelle;
        });
        lierTags(recette, contenu.tags()); // après l'insertion : le lien a besoin de l'id de la recette
        return recette;
    }

    @Override
    @Transactional
    public Recette updateWith(Long id, Consumer<Recette> changes, Contenu contenu) {
        return updateWith(id, recette -> {
            changes.accept(recette);
            remplacer(recette, contenu);
        });
    }

    /**
     * Une liste envoyée remplace l'ancienne : on supprime tout puis on recrée (les id des éléments changent).
     * flush entre les deux : sinon Hibernate insère avant de supprimer et « un ordre par recette » échoue.
     */
    private void remplacer(Recette recette, Contenu contenu) {
        if (contenu.vide()) return;
        requireContenuModifiable(recette);
        if (contenu.ingredients() != null) recette.getIngredients().clear();
        if (contenu.etapes() != null) recette.getEtapes().clear();
        if (contenu.ustensiles() != null) recette.getUstensiles().clear();
        if (contenu.tags() != null) {
            recetteTags.deleteAll(recette.getTags());
            recette.getTags().clear();
        }
        repository.flush();
        ajouter(recette, contenu);
        lierTags(recette, contenu.tags());
    }

    /** Un lien par tag (doublons « Dessert »/« dessert » réunis) ; ajouté aussi à la recette pour la réponse. */
    private void lierTags(Recette recette, List<String> noms) {
        if (noms == null) return;
        noms.stream().map(nom -> tags.findOrCreate(nom).tag()).distinct().forEach(tag -> {
            var id = new CompositeId2Long();
            id.setCle1(recette.getId());
            id.setCle2(tag.getId());
            var lien = new RecetteTag();
            lien.setId(id);
            lien.setRecette(recette);
            lien.setTag(tag);
            recette.getTags().add(recetteTags.save(lien));
        });
    }

    /** Rattache les nouveaux éléments à la recette ; la cascade les enregistre avec elle. */
    private static void ajouter(Recette recette, Contenu contenu) {
        ajouter(recette.getIngredients(), contenu.ingredients(), ingredient -> ingredient.setRecette(recette));
        ajouter(recette.getEtapes(), contenu.etapes(), etape -> etape.setRecette(recette));
        ajouter(recette.getUstensiles(), contenu.ustensiles(), ustensile -> ustensile.setRecette(recette));
        recette.getEtapes().sort(Comparator.comparing(Etape::getOrdre)); // réponse déjà triée, comme au chargement
    }

    private static <E> void ajouter(List<E> elements, List<E> nouveaux, Consumer<E> rattacher) {
        if (nouveaux == null) return;
        nouveaux.forEach(rattacher);
        elements.addAll(nouveaux);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Recette> findByAuteur(Long auteurId, Pageable pageable) {
        return repository.findAllVisibleByAuteur(auteurId, currentPersonne.optionalId(), pageable);
    }

    @Override
    public void requireContenuModifiable(Recette recette) {
        if (avis.existsByRecetteId(recette.getId())) throw new ConflictException(CONTENU_FIGE);
    }

    /** Recette commentée : on compare le contenu avant/après ; seul un changement d'état passe. */
    @Override
    protected Consumer<Recette> prepareUpdate(Recette avant) {
        if (!avis.existsByRecetteId(avant.getId())) return apres -> {};
        var champs = ChampsFiges.de(avant);
        return apres -> {
            if (!champs.equals(ChampsFiges.de(apres))) throw new ConflictException(CONTENU_FIGE + " Seul son état peut encore changer.");
        };
    }

    @Override
    protected Optional<Recette> findVisible(Long id, Long moi) { return repository.findVisible(id, moi); }

    @Override
    protected Page<Recette> findAllVisible(Long moi, Pageable pageable) { return repository.findAllVisible(moi, pageable); }

    @Override
    protected Long proprietaire(Recette recette) { return recette.getAuteur().getId(); }

    @Override
    protected void prepareCreate(Recette recette) {
        recette.setAuteur(currentPersonne.reference());
    }

    /** Date de première publication fixée par le serveur, jamais effacée ensuite (les mappers ne la copient pas). */
    @Override
    protected void prepareSave(Recette recette) {
        images.requireUtilisable(recette.getImg());
        if (recette.getEtat() == EtatRecette.PUBLIC && recette.getDatePublication() == null) {
            recette.setDatePublication(clock.instant().truncatedTo(ChronoUnit.MICROS));
        }
    }

    /** Tous les champs figés par le premier avis (tout sauf l'état) : à compléter si Recette gagne un champ de contenu. */
    private record ChampsFiges(String titre, String description, Categorie categorie, Integer preparationMinutes,
            Integer cuissonMinutes, Integer reposMinutes, Integer portions, String conseils, Long imgId) {
        static ChampsFiges de(Recette recette) {
            return new ChampsFiges(recette.getTitre(), recette.getDescription(), recette.getCategorie(),
                    recette.getPreparationMinutes(), recette.getCuissonMinutes(), recette.getReposMinutes(),
                    recette.getPortions(), recette.getConseils(), recette.getImg() == null ? null : recette.getImg().getId());
        }
    }
}
