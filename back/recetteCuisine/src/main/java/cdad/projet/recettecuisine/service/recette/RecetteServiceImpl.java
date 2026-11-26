package cdad.projet.recettecuisine.service.recette;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.commons.Horodatage;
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

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Recette complète : ses champs, ses listes (ingrédients, étapes, ustensiles) et ses tags (par leur nom).
 * L'auteur est la personne connectée (le DTO n'a pas de champ auteur).
 * Droits : je vois les recettes publiques et les miennes ; je ne modifie et ne supprime que les miennes.
 * Dès le premier avis, le contenu est figé (seul l'état peut changer) ; la suppression reste possible.
 */
@Service
public class RecetteServiceImpl extends AbstractService<Recette, Long, RecetteRepository> implements RecetteService {
    private static final String CONTENU_FIGE = "Cette recette a déjà reçu un avis : son contenu ne peut plus être modifié.";
    // Fuseau des filtres de date : un jour saisi (« 2000-01-01 ») est un jour en France.
    private static final ZoneId FUSEAU_FILTRES = ZoneId.of("Europe/Paris");

    private final AvisRepository avis;
    private final RecetteTagRepository recetteTags;
    private final TagService tags;
    private final ImgService images;
    private final EntityManager entityManager;

    public RecetteServiceImpl(RecetteRepository repository, CurrentPersonne currentPersonne, AvisRepository avis,
            RecetteTagRepository recetteTags, TagService tags, ImgService images, EntityManager entityManager) {
        super(repository, currentPersonne);
        this.avis = avis;
        this.recetteTags = recetteTags;
        this.tags = tags;
        this.images = images;
        this.entityManager = entityManager;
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
        // Verrou de version : Hibernate n'augmente la version de la recette que si un de SES champs change.
        // Remplacer seulement une liste (ingrédients, étapes, ustensiles, tags) modifie d'autres tables : sans cette
        // ligne, la version resterait la même et un vieil onglet pourrait écraser les listes sans recevoir de 409.
        // OPTIMISTIC_FORCE_INCREMENT : version + 1 à la fin de la transaction, même si aucun champ n'a changé.
        entityManager.lock(recette, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
        if (contenu.ingredients() != null) recette.getIngredients().clear();
        if (contenu.etapes() != null) recette.getEtapes().clear();
        if (contenu.ustensiles() != null) recette.getUstensiles().clear();
        List<Long> anciensTags = contenu.tags() != null ? delierTags(recette) : List.of();
        repository.flush();
        ajouter(recette, contenu);
        lierTags(recette, contenu.tags());
        // Après avoir lié les nouveaux : un tag retiré puis renvoyé dans la même liste est encore utilisé, il reste.
        tags.supprimerInutilises(anciensTags);
    }

    /** Un lien par tag (doublons « Dessert »/« dessert » réunis) ; ajouté aussi à la recette pour la réponse. */
    private void lierTags(Recette recette, List<String> noms) {
        if (noms == null) return;
        for (int i = 0; i < noms.size(); i++) {
            var tag = tags.findOrCreate(noms.get(i), "tags[" + i + "]");
            if (recette.getTags().stream().anyMatch(lien -> lien.getTag().equals(tag))) continue; // doublon de casse
            var id = new CompositeId2Long();
            id.setCle1(recette.getId());
            id.setCle2(tag.getId());
            var lien = new RecetteTag();
            lien.setId(id);
            lien.setRecette(recette);
            lien.setTag(tag);
            recette.getTags().add(recetteTags.save(lien));
        }
    }

    /** Retire tous les liens de tags de la recette ; renvoie les id des tags retirés (à supprimer s'ils ne servent plus). */
    private List<Long> delierTags(Recette recette) {
        var ids = recette.getTags().stream().map(lien -> lien.getTag().getId()).toList();
        recetteTags.deleteAll(recette.getTags());
        recette.getTags().clear();
        return ids;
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
    public Page<Recette> rechercher(Filtres filtres, Pageable pageable) {
        var lendemainMax = filtres.dateMax() == null ? null : filtres.dateMax().plusDays(1); // dateMax incluse
        var tags = nomsTags(filtres.tags());
        return repository.rechercher(filtres.auteurId(), tags, tags.size(), filtres.etat(),
                motifRecherche(filtres.recherche()), filtres.categorie(), debutJour(filtres.dateMin()),
                debutJour(lendemainMax), filtres.mesFavoris(), currentPersonne.optionalId(), pageable);
    }

    /** Noms de tags cherchés → forme enregistrée, sans vide ni doublon (« four », « Four » : un seul). */
    private static List<String> nomsTags(List<String> noms) {
        if (noms == null) return List.of();
        return noms.stream().map(TagService::normaliser).filter(nom -> nom != null && !nom.isEmpty()).distinct().toList();
    }

    /** Texte cherché → motif LIKE « contient », casse ignorée ; null si rien à chercher. */
    private static String motifRecherche(String recherche) {
        if (recherche == null || recherche.isBlank()) return null;
        return "%" + recherche.strip().toLowerCase(Locale.ROOT) + "%";
    }

    /** Début du jour, heure de France (les dates des filtres sont des jours du calendrier) ; null si pas de date. */
    private static Instant debutJour(LocalDate jour) {
        return jour == null ? null : jour.atStartOfDay(FUSEAU_FILTRES).toInstant();
    }

    @Override
    public void requireContenuModifiable(Recette recette) {
        if (avis.existsByRecetteId(recette.getId())) throw new ConflictException(CONTENU_FIGE);
    }

    /** Recette notée : on compare le contenu avant/après ; seul un changement d'état passe. */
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
    protected Page<Recette> findAllVisible(Long moi, Pageable pageable) {
        return repository.rechercher(null, List.of(), 0, null, null, null, null, null, false, moi, pageable);
    }

    @Override
    protected Long proprietaire(Recette recette) { return recette.getAuteur().getId(); }

    @Override
    protected void prepareCreate(Recette recette) {
        recette.setAuteur(currentPersonne.reference());
    }

    /** Ses tags partent avec elle : ceux qui ne servent plus à aucune autre recette sont supprimés de la base. */
    @Override
    protected void prepareDelete(Recette recette) {
        tags.supprimerInutilises(delierTags(recette));
    }

    /** Date de première publication fixée par le serveur, jamais effacée ensuite (les mappers ne la copient pas). */
    @Override
    protected void prepareSave(Recette recette) {
        images.requireUtilisable(recette.getImg());
        if (recette.getEtat() == EtatRecette.PUBLIC && recette.getDatePublication() == null) {
            recette.setDatePublication(Horodatage.maintenant());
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
