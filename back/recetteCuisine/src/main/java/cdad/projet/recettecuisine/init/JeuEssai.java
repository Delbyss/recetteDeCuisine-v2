package cdad.projet.recettecuisine.init;

import cdad.projet.recettecuisine.api.dtos.personne.PersonneInscriptionDto;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.commons.Horodatage;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.persistance.entities.associations.Commentaire;
import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;
import cdad.projet.recettecuisine.service.InscriptionService;
import cdad.projet.recettecuisine.service.PersonneService;
import cdad.projet.recettecuisine.service.associations.AvisService;
import cdad.projet.recettecuisine.service.associations.CommentaireService;
import cdad.projet.recettecuisine.service.associations.ConsultationService;
import cdad.projet.recettecuisine.service.associations.FavoriService;
import cdad.projet.recettecuisine.service.img.ImgService;
import cdad.projet.recettecuisine.service.recette.RecetteService;

import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.function.Function;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Jeu d'essai créé au démarrage, seulement si la base est vide (aucune personne). Désactivable :
 * app.jeu-essai.enabled=false (variable JEU_ESSAI=false).
 * <p>
 * Tout passe par les services, comme une requête de l'API : chaque règle métier (droits, visibilité, gel d'une
 * recette notée, contrôle des images…) est rejouée. Une règle cassée fait échouer le démarrage : deuxième couche de test.
 * <p>
 * Comptes (mot de passe : motdepasse) :
 * <ul>
 *   <li>lea@mijote.test : Léa, sans recette ni image ; donne des avis, commente, met en favori.</li>
 *   <li>malik@mijote.test : Malik, 3 recettes (1 publique, 2 privées).</li>
 *   <li>camille@mijote.test : Camille, 8 recettes publiques (de quoi tester la pagination, ex. ?size=4).</li>
 * </ul>
 * Comptes de remplissage (mot de passe : 12345678) :
 * <ul>
 *   <li>sofia@mijote.test : Sofia, 10 recettes du monde (1 privée) + 20 courtes (1 privée).</li>
 *   <li>theo@mijote.test : Théo, 10 recettes de bistrot (1 privée) + 20 courtes (1 privée).</li>
 *   <li>ines@mijote.test : Inès, 9 recettes légères et gourmandes (1 privée) + 20 courtes (1 privée).</li>
 * </ul>
 * Foule (mot de passe : 12345678) : 30 personnes de plus (jeu-essai/activite.json, mail prénom@mijote.test, ex.
 * elise@mijote.test) qui regardent, notent, commentent et mettent en favori les recettes publiques, au hasard ;
 * les 12 plus récentes (première page de l'accueil) en reçoivent davantage.
 * Recettes courtes : en fin de classe (COURTES_*), pour remplir la recherche et la pagination ; leur photo est
 * jeu-essai/<titre en minuscules sans accents>.jpg quand le fichier existe.
 * En tout 100 recettes, dont 92 publiques et 90 avec photo, publiées sur les 3 dernières années (filtre de date).
 * Images : src/main/resources/jeu-essai/ (licences dans LICENCES.md).
 */
@Component
@ConditionalOnBooleanProperty(name = "app.jeu-essai.enabled", matchIfMissing = true)
public class JeuEssai {
    private static final Logger LOG = LoggerFactory.getLogger(JeuEssai.class);
    private static final String MOT_DE_PASSE = "motdepasse";
    // Pour les essais rapides : le plus court accepté par l'inscription (8 caractères au moins).
    private static final String MOT_DE_PASSE_COURT = "12345678";
    // Les publications du jeu d'essai commencent 3 ans avant le démarrage
    private static final Duration ANCIENNETE = Duration.ofDays(3 * 365);
    // Écart entre deux publications : 1 à 21 jours, tiré au hasard (même tirage à chaque démarrage)
    private static final int ECART_MAX_JOURS = 21;
    // Nombre de tags d'une recette tiré entre 0 et 10 (le maximum permis) : ses propres tags d'abord,
    // complétés par ces tags qui vont à toutes les recettes
    private static final int TAGS_MAX = 10;
    // Première page de l'accueil : ces recettes reçoivent plus de vues, d'avis, de commentaires et de favoris
    private static final int RECETTES_A_LA_UNE = 12;
    // Chance qu'une personne qui regarde la recette la note, la commente, la mette en favori
    private record Probabilites(double avis, double commentaire, double favori) {}
    private static final Probabilites PROBAS_A_LA_UNE = new Probabilites(0.45, 0.2, 0.3);
    private static final Probabilites PROBAS_AUTRES = new Probabilites(0.25, 0.08, 0.15);
    // Étoiles tirées dans cette liste : surtout de bonnes notes, quelques mauvaises
    private static final List<Integer> ETOILES = List.of(5, 5, 5, 4, 4, 4, 4, 3, 3, 2, 1);
    private static final List<String> TAGS_COMMUNS = List.of("Facile", "Familial", "Économique", "Convivial",
            "Fait_maison", "Débutant", "Gourmand", "Partage", "Tradition", "Saison");

    private final PersonneRepository personnesEnBase;
    private final InscriptionService inscriptions;
    private final PersonneService personnes;
    private final ImgService images;
    private final RecetteService recettes;
    private final AvisService avis;
    private final CommentaireService commentaires;
    private final FavoriService favoris;
    private final ConsultationService consultations;
    private final Random hasard = new Random(42);
    // Tirage à part : ajouter des tags ne décale pas les dates de publication
    private final Random hasardTags = new Random(7);
    // Activité de la foule : son propre tirage aussi
    private final Random hasardActivite = new Random(2026);
    private Instant maintenant;
    private Instant publication;

    public JeuEssai(PersonneRepository personnesEnBase, InscriptionService inscriptions, PersonneService personnes,
            ImgService images, RecetteService recettes, AvisService avis, CommentaireService commentaires,
            FavoriService favoris, ConsultationService consultations) {
        this.personnesEnBase = personnesEnBase;
        this.inscriptions = inscriptions;
        this.personnes = personnes;
        this.images = images;
        this.recettes = recettes;
        this.avis = avis;
        this.commentaires = commentaires;
        this.favoris = favoris;
        this.consultations = consultations;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void creer() {
        if (personnesEnBase.count() > 0) {
            LOG.info("Jeu d'essai ignoré : la base contient déjà des données.");
            return;
        }
        maintenant = Horodatage.maintenant();
        publication = maintenant.minus(ANCIENNETE);

        // ---------- Personnes ----------
        var lea = inscrire("Léa", "lea@mijote.test", MOT_DE_PASSE);
        var malik = inscrire("Malik", "malik@mijote.test", MOT_DE_PASSE);
        var camille = inscrire("Camille", "camille@mijote.test", MOT_DE_PASSE);
        var sofia = inscrire("Sofia", "sofia@mijote.test", MOT_DE_PASSE_COURT);
        var theo = inscrire("Théo", "theo@mijote.test", MOT_DE_PASSE_COURT);
        var ines = inscrire("Inès", "ines@mijote.test", MOT_DE_PASSE_COURT);
        Connexion.enTantQue(malik, () -> avatar(malik, "avatar-malik.png"));
        Connexion.enTantQue(camille, () -> avatar(camille, "avatar-camille.png"));
        Connexion.enTantQue(sofia, () -> avatar(sofia, "avatar-sofia.png"));
        Connexion.enTantQue(theo, () -> avatar(theo, "avatar-theo.png"));
        Connexion.enTantQue(ines, () -> avatar(ines, "avatar-ines.png"));

        // ---------- Remplissage : 60 recettes courtes sans photo ----------
        // Créées en premier : publiées plus tôt, elles passent après les recettes avec photo sur l'accueil.
        var remplissage = new ArrayList<Recette>();
        Connexion.enTantQue(sofia, () -> remplissage.addAll(creerCourtes(COURTES_SOFIA)));
        Connexion.enTantQue(theo, () -> remplissage.addAll(creerCourtes(COURTES_THEO)));
        Connexion.enTantQue(ines, () -> remplissage.addAll(creerCourtes(COURTES_INES)));

        // ---------- Recettes de Malik : 1 publique, 2 privées ----------
        var recettesMalik = new ArrayList<Recette>();
        Connexion.enTantQue(malik, () -> {
            recettesMalik.add(creer("houmous.jpg", r -> {
                r.setTitre("Houmous maison");
                r.setDescription("Le houmous crémeux à servir avec du pain pita ou des légumes croquants.");
                r.setCategorie(Categorie.APERITIF);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(6);
                r.setPreparationMinutes(15);
                r.setCuissonMinutes(0);
                r.setConseils("Gardez un peu d'eau de cuisson des pois chiches pour ajuster la texture.");
            }, contenu(
                    List.of("400 g de pois chiches cuits", "2 c. à s. de tahini", "1 citron", "1 gousse d'ail",
                            "3 c. à s. d'huile d'olive", "1 pincée de cumin", "Sel"),
                    List.of("Égoutter les pois chiches en gardant un peu de leur jus.",
                            "Mixer tous les ingrédients jusqu'à obtenir une crème lisse.",
                            "Rectifier l'assaisonnement et servir avec un filet d'huile d'olive."),
                    List.of("Mixeur"),
                    List.of("Végétarien", "Rapide", "Apéro"))));

            recettesMalik.add(creer("citronnade.jpg", r -> {
                r.setTitre("Citronnade à la menthe");
                r.setDescription("Ma recette pour les après-midis d'été, encore en test.");
                r.setCategorie(Categorie.BOISSON);
                r.setEtat(EtatRecette.PRIVE);
                r.setPortions(8);
                r.setPreparationMinutes(10);
                r.setReposMinutes(60);
            }, contenu(
                    List.of("4 citrons", "100 g de sucre", "2 L d'eau fraîche", "1 bouquet de menthe"),
                    List.of("Presser les citrons.", "Dissoudre le sucre dans un peu d'eau tiède.",
                            "Mélanger le tout avec l'eau fraîche et la menthe, laisser reposer au frais."),
                    List.of("Presse-agrumes", "Carafe"),
                    List.of("Été", "Maison"))));

            // Recette minimale : seulement les champs obligatoires (ni image, ni durée, ni tag, ni ustensile).
            recettesMalik.add(creer(null, r -> {
                r.setTitre("Quiche lorraine");
                r.setCategorie(Categorie.PLAT);
                r.setEtat(EtatRecette.PRIVE);
                r.setPortions(4);
            }, contenu(
                    List.of("1 pâte brisée", "200 g de lardons", "3 œufs", "20 cl de crème fraîche"),
                    List.of("Cuire la pâte à blanc 10 minutes.", "Mélanger œufs et crème, ajouter les lardons.",
                            "Verser sur la pâte et cuire 30 minutes à 180 °C."),
                    null, null)));
        });

        // ---------- Recettes de Camille : 8 publiques ----------
        var recettesCamille = new ArrayList<Recette>();
        Connexion.enTantQue(camille, () -> {
            recettesCamille.add(creer("crepes.jpg", r -> {
                r.setTitre("Crêpes chocolat-banane");
                r.setDescription("Des crêpes fines garnies de banane, de chantilly et de sauce chocolat.");
                r.setCategorie(Categorie.PETIT_DEJ_BRUNCH);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(15);
                r.setCuissonMinutes(20);
                r.setReposMinutes(60);
                r.setConseils("Laissez reposer la pâte : les crêpes seront plus souples.");
            }, contenu(
                    List.of("250 g de farine", "4 œufs", "50 cl de lait", "1 pincée de sel", "2 bananes",
                            "100 g de chocolat noir", "Chantilly"),
                    List.of("Mélanger la farine et le sel, ajouter les œufs puis le lait petit à petit.",
                            "Laisser reposer la pâte une heure.",
                            "Cuire les crêpes dans une poêle chaude légèrement beurrée.",
                            "Garnir de banane, de chantilly et de chocolat fondu."),
                    List.of("Poêle à crêpes", "Fouet", "Louche"),
                    List.of("Chocolat", "Classique", "Goûter"))));

            recettesCamille.add(creer("ratatouille.jpg", r -> {
                r.setTitre("Ratatouille au four");
                r.setDescription("Tian de légumes du soleil en rosace, confit au four.");
                r.setCategorie(Categorie.PLAT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(6);
                r.setPreparationMinutes(30);
                r.setCuissonMinutes(60);
            }, contenu(
                    List.of("2 courgettes", "1 aubergine", "4 tomates", "1 oignon", "2 gousses d'ail",
                            "Herbes de Provence", "Huile d'olive"),
                    List.of("Faire revenir l'oignon et l'ail émincés, les étaler au fond du plat.",
                            "Couper les légumes en fines rondelles et les disposer en rosace.",
                            "Arroser d'huile d'olive, parsemer d'herbes et cuire 1 h à 180 °C."),
                    List.of("Plat à gratin", "Mandoline"),
                    List.of("Végétarien", "Four", "Provence"))));

            recettesCamille.add(creer("soupe-oignon.jpg", r -> {
                r.setTitre("Soupe à l'oignon gratinée");
                r.setCategorie(Categorie.SOUPE);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(20);
                r.setCuissonMinutes(50);
            }, contenu(
                    List.of("6 oignons", "40 g de beurre", "1 L de bouillon de bœuf", "Pain de campagne",
                            "150 g de comté râpé"),
                    List.of("Émincer les oignons et les faire dorer longuement dans le beurre.",
                            "Mouiller avec le bouillon et laisser mijoter 30 minutes.",
                            "Verser dans des bols, couvrir de pain et de fromage, gratiner au four."),
                    List.of("Cocotte", "Bols allant au four"),
                    List.of("Classique", "Hiver", "Four"))));

            recettesCamille.add(creer("tarte-tatin.jpg", r -> {
                r.setTitre("Tarte tatin");
                r.setDescription("La tarte aux pommes renversée et caramélisée.");
                r.setCategorie(Categorie.DESSERT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(8);
                r.setPreparationMinutes(25);
                r.setCuissonMinutes(45);
                r.setConseils("Démoulez tiède : froide, le caramel colle au moule.");
            }, contenu(
                    List.of("1 pâte feuilletée", "8 pommes", "150 g de sucre", "60 g de beurre"),
                    List.of("Faire un caramel avec le sucre et le beurre directement dans le moule.",
                            "Disposer les pommes en quartiers serrés sur le caramel.",
                            "Couvrir de pâte, rentrer les bords et cuire 45 minutes à 190 °C.",
                            "Retourner la tarte sur un plat."),
                    List.of("Moule à manqué"),
                    List.of("Classique", "Four"))));

            recettesCamille.add(creer("salade-nicoise.jpg", r -> {
                r.setTitre("Salade niçoise");
                r.setCategorie(Categorie.ENTREE);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(2);
                r.setPreparationMinutes(20);
                r.setCuissonMinutes(10);
            }, contenu(
                    List.of("Salade verte", "2 œufs", "1 pavé de thon", "Haricots verts", "Tomates cerises",
                            "Olives noires", "Oignon rouge"),
                    List.of("Cuire les œufs 9 minutes et les haricots verts 6 minutes.",
                            "Saisir le thon 1 minute de chaque côté.",
                            "Disposer tous les ingrédients sur l'assiette."),
                    List.of(),
                    List.of("Été", "Provence"))));

            recettesCamille.add(creer("gratin.jpg", r -> {
                r.setTitre("Gratin dauphinois");
                r.setDescription("Pommes de terre fondantes cuites dans la crème, sans fromage, comme en Dauphiné.");
                r.setCategorie(Categorie.ACCOMPAGNEMENT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(6);
                r.setPreparationMinutes(20);
                r.setCuissonMinutes(90);
            }, contenu(
                    List.of("1,5 kg de pommes de terre", "50 cl de crème", "50 cl de lait", "1 gousse d'ail",
                            "Noix de muscade"),
                    List.of("Frotter le plat avec l'ail.", "Trancher finement les pommes de terre.",
                            "Les cuire 10 minutes dans le lait et la crème.",
                            "Verser dans le plat et cuire 1 h 30 à 150 °C."),
                    List.of("Plat à gratin", "Mandoline"),
                    List.of("Végétarien", "Four", "Classique"))));

            recettesCamille.add(creer(null, r -> {
                r.setTitre("Bœuf bourguignon");
                r.setDescription("Le grand classique mijoté au vin rouge, encore meilleur réchauffé.");
                r.setCategorie(Categorie.PLAT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(6);
                r.setPreparationMinutes(30);
                r.setCuissonMinutes(180);
                r.setReposMinutes(720);
                r.setConseils("Faites mariner la viande la veille dans le vin.");
            }, contenu(
                    List.of("1,5 kg de bœuf à braiser", "75 cl de vin rouge", "200 g de lardons", "2 carottes",
                            "2 oignons", "250 g de champignons", "Bouquet garni"),
                    List.of("Faire mariner la viande avec le vin, les carottes et les oignons pendant 12 h.",
                            "Égoutter et faire dorer la viande avec les lardons.",
                            "Ajouter la marinade et le bouquet garni, laisser mijoter 3 h à feu doux.",
                            "Ajouter les champignons poêlés 30 minutes avant la fin."),
                    List.of("Cocotte en fonte"),
                    List.of("Classique", "Hiver", "Mijoté"))));

            recettesCamille.add(creer(null, r -> {
                r.setTitre("Mousse au chocolat");
                r.setCategorie(Categorie.DESSERT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(6);
                r.setPreparationMinutes(20);
                r.setCuissonMinutes(0);
                r.setReposMinutes(240);
            }, contenu(
                    List.of("200 g de chocolat noir", "6 œufs", "1 pincée de sel"),
                    List.of("Faire fondre le chocolat au bain-marie.",
                            "Séparer les blancs des jaunes, mélanger les jaunes au chocolat tiédi.",
                            "Monter les blancs en neige avec le sel et les incorporer délicatement.",
                            "Laisser prendre 4 h au réfrigérateur."),
                    List.of("Fouet électrique", "Saladier"),
                    List.of("Chocolat", "Rapide"))));
        });

        // ---------- Recettes de Sofia : 10 du monde, 1 privée ----------
        var recettesSofia = new ArrayList<Recette>();
        Connexion.enTantQue(sofia, () -> {
            recettesSofia.add(creer("pad-thai.jpg", r -> {
                r.setTitre("Pad thaï aux crevettes");
                r.setDescription("Nouilles de riz sautées, sauce aigre-douce, cacahuètes et citron vert.");
                r.setCategorie(Categorie.PLAT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(2);
                r.setPreparationMinutes(20);
                r.setCuissonMinutes(10);
                r.setConseils("Préparez tout avant d'allumer le feu : la cuisson au wok va très vite.");
            }, contenu(
                    List.of("200 g de nouilles de riz", "12 crevettes", "2 œufs", "100 g de pousses de soja",
                            "3 c. à s. de sauce poisson", "2 c. à s. de sucre de palme", "Cacahuètes", "1 citron vert"),
                    List.of("Faire tremper les nouilles 10 minutes dans l'eau chaude.",
                            "Saisir les crevettes au wok, puis pousser sur le côté et brouiller les œufs.",
                            "Ajouter nouilles, sauce poisson et sucre, mélanger 2 minutes.",
                            "Servir avec le soja, les cacahuètes concassées et le citron vert."),
                    List.of("Wok"),
                    List.of("Asie", "Rapide", "Monde"))));

            recettesSofia.add(creer("curry-pois-chiches.jpg", r -> {
                r.setTitre("Curry de pois chiches");
                r.setDescription("Un curry doux au lait de coco, prêt en une demi-heure.");
                r.setCategorie(Categorie.PLAT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(10);
                r.setCuissonMinutes(25);
            }, contenu(
                    List.of("500 g de pois chiches cuits", "40 cl de lait de coco", "400 g de tomates concassées",
                            "1 oignon", "2 c. à s. de pâte de curry", "Coriandre fraîche"),
                    List.of("Faire revenir l'oignon émincé avec la pâte de curry.",
                            "Ajouter les tomates et le lait de coco, laisser frémir 10 minutes.",
                            "Ajouter les pois chiches et cuire encore 10 minutes.",
                            "Parsemer de coriandre et servir avec du riz."),
                    List.of("Sauteuse"),
                    List.of("Végétarien", "Monde", "Épicé"))));

            recettesSofia.add(creer("guacamole.jpg", r -> {
                r.setTitre("Guacamole");
                r.setDescription("Avocats écrasés au citron vert, à servir avec des chips de maïs.");
                r.setCategorie(Categorie.APERITIF);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(10);
                r.setCuissonMinutes(0);
                r.setConseils("Gardez le noyau dans le guacamole pour qu'il noircisse moins vite.");
            }, contenu(
                    List.of("3 avocats mûrs", "1 citron vert", "1 petit oignon rouge", "1 tomate", "Coriandre",
                            "Piment", "Sel"),
                    List.of("Écraser la chair des avocats à la fourchette avec le jus de citron.",
                            "Ajouter l'oignon, la tomate et la coriandre hachés.",
                            "Saler, pimenter à son goût et servir aussitôt."),
                    List.of("Fourchette", "Saladier"),
                    List.of("Végétarien", "Apéro", "Froid"))));

            recettesSofia.add(creer("taboule.jpg", r -> {
                r.setTitre("Taboulé libanais");
                r.setDescription("Beaucoup de persil, un peu de boulgour : le vrai taboulé.");
                r.setCategorie(Categorie.ENTREE);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(25);
                r.setCuissonMinutes(0);
                r.setReposMinutes(30);
            }, contenu(
                    List.of("3 bouquets de persil plat", "1 bouquet de menthe", "50 g de boulgour fin", "3 tomates",
                            "2 citrons", "Huile d'olive", "Sel"),
                    List.of("Faire gonfler le boulgour dans le jus des citrons.",
                            "Hacher finement le persil, la menthe et les tomates.",
                            "Mélanger le tout avec l'huile d'olive, saler et laisser reposer au frais."),
                    List.of("Couteau de chef", "Planche"),
                    List.of("Végétarien", "Été", "Orient"))));

            recettesSofia.add(creer("soupe-miso.jpg", r -> {
                r.setTitre("Soupe miso");
                r.setDescription("Bouillon japonais au miso, tofu et algues.");
                r.setCategorie(Categorie.SOUPE);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(2);
                r.setPreparationMinutes(5);
                r.setCuissonMinutes(10);
            }, contenu(
                    List.of("50 cl de bouillon dashi", "2 c. à s. de miso", "100 g de tofu soyeux",
                            "1 c. à s. d'algues wakamé", "1 oignon nouveau"),
                    List.of("Chauffer le bouillon sans le faire bouillir.",
                            "Délayer le miso dans une louche de bouillon puis le reverser.",
                            "Ajouter le tofu en dés, les algues et l'oignon émincé."),
                    List.of("Casserole"),
                    List.of("Asie", "Léger", "Rapide"))));

            recettesSofia.add(creer("tiramisu.jpg", r -> {
                r.setTitre("Tiramisu");
                r.setDescription("Le dessert italien au mascarpone et au café.");
                r.setCategorie(Categorie.DESSERT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(6);
                r.setPreparationMinutes(25);
                r.setCuissonMinutes(0);
                r.setReposMinutes(360);
                r.setConseils("Il est encore meilleur préparé la veille.");
            }, contenu(
                    List.of("250 g de mascarpone", "3 œufs", "80 g de sucre", "24 biscuits à la cuillère",
                            "30 cl de café fort", "Cacao amer"),
                    List.of("Fouetter les jaunes avec le sucre, ajouter le mascarpone.",
                            "Monter les blancs en neige et les incorporer.",
                            "Tremper rapidement les biscuits dans le café et alterner avec la crème.",
                            "Laisser 6 h au frais et saupoudrer de cacao avant de servir."),
                    List.of("Fouet électrique", "Plat rectangulaire"),
                    List.of("Italie", "Classique", "Froid"))));

            recettesSofia.add(creer("pancakes.jpg", r -> {
                r.setTitre("Pancakes moelleux");
                r.setDescription("Épais et légers, pour le brunch du dimanche.");
                r.setCategorie(Categorie.PETIT_DEJ_BRUNCH);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(10);
                r.setCuissonMinutes(20);
            }, contenu(
                    List.of("250 g de farine", "1 sachet de levure", "2 œufs", "30 cl de lait", "40 g de beurre fondu",
                            "2 c. à s. de sucre", "Sirop d'érable"),
                    List.of("Mélanger farine, levure et sucre.", "Ajouter les œufs, le lait puis le beurre fondu.",
                            "Cuire de petites louches de pâte dans une poêle chaude, 2 minutes par face.",
                            "Servir avec du sirop d'érable."),
                    List.of("Poêle", "Louche"),
                    List.of("Brunch", "Goûter", "Rapide"))));

            recettesSofia.add(creer(null, r -> {
                r.setTitre("Lassi à la mangue");
                r.setDescription("Boisson indienne au yaourt et à la mangue, très rafraîchissante.");
                r.setCategorie(Categorie.BOISSON);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(2);
                r.setPreparationMinutes(5);
                r.setCuissonMinutes(0);
            }, contenu(
                    List.of("1 mangue bien mûre", "250 g de yaourt nature", "10 cl de lait", "1 c. à s. de miel",
                            "1 pincée de cardamome"),
                    List.of("Peler la mangue et la couper en morceaux.",
                            "Mixer tous les ingrédients jusqu'à obtenir une boisson lisse.",
                            "Servir bien frais."),
                    List.of("Blender"),
                    List.of("Monde", "Été", "Fruits"))));

            recettesSofia.add(creer("naans.jpg", r -> {
                r.setTitre("Naans au fromage");
                r.setDescription("Pains indiens moelleux fourrés au fromage fondu, cuits à la poêle.");
                r.setCategorie(Categorie.ACCOMPAGNEMENT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(6);
                r.setPreparationMinutes(20);
                r.setCuissonMinutes(15);
                r.setReposMinutes(60);
            }, contenu(
                    List.of("300 g de farine", "1 yaourt nature", "1 sachet de levure", "10 cl d'eau tiède",
                            "6 portions de fromage fondu", "Beurre"),
                    List.of("Mélanger farine, levure, yaourt et eau, pétrir et laisser lever 1 h.",
                            "Diviser en 6 boules, les étaler et placer une portion de fromage au centre.",
                            "Refermer, aplatir et cuire 2 à 3 minutes par face dans une poêle sèche.",
                            "Badigeonner de beurre à la sortie du feu."),
                    List.of("Poêle", "Rouleau à pâtisserie"),
                    List.of("Monde", "Fromage"))));

            recettesSofia.add(creer("falafels.jpg", r -> {
                r.setTitre("Falafels");
                r.setDescription("Boulettes de pois chiches aux herbes, encore en réglage.");
                r.setCategorie(Categorie.APERITIF);
                r.setEtat(EtatRecette.PRIVE);
                r.setPortions(4);
                r.setPreparationMinutes(30);
                r.setCuissonMinutes(15);
                r.setReposMinutes(720);
            }, contenu(
                    List.of("250 g de pois chiches secs", "1 oignon", "2 gousses d'ail", "1 bouquet de persil",
                            "1 c. à c. de cumin", "Huile de friture"),
                    List.of("Faire tremper les pois chiches secs une nuit.",
                            "Mixer avec l'oignon, l'ail, le persil et le cumin.",
                            "Former des boulettes et les frire 3 à 4 minutes."),
                    List.of("Mixeur", "Friteuse"),
                    List.of("Végétarien", "Orient"))));
        });

        // ---------- Recettes de Théo : 10 de bistrot, 1 privée ----------
        var recettesTheo = new ArrayList<Recette>();
        Connexion.enTantQue(theo, () -> {
            recettesTheo.add(creer("quiche-poireaux.jpg", r -> {
                r.setTitre("Quiche aux poireaux");
                r.setDescription("Fondue de poireaux et appareil crémeux sur pâte brisée.");
                r.setCategorie(Categorie.PLAT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(6);
                r.setPreparationMinutes(20);
                r.setCuissonMinutes(40);
            }, contenu(
                    List.of("1 pâte brisée", "3 poireaux", "3 œufs", "20 cl de crème", "100 g de gruyère râpé",
                            "Beurre"),
                    List.of("Faire fondre les poireaux émincés dans le beurre 15 minutes.",
                            "Battre les œufs avec la crème et le fromage.",
                            "Étaler les poireaux sur la pâte, verser l'appareil et cuire 35 minutes à 180 °C."),
                    List.of("Moule à tarte"),
                    List.of("Végétarien", "Four", "Classique"))));

            recettesTheo.add(creer("blanquette.jpg", r -> {
                r.setTitre("Blanquette de veau");
                r.setDescription("Le plat du dimanche, sauce blanche onctueuse et champignons.");
                r.setCategorie(Categorie.PLAT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(6);
                r.setPreparationMinutes(30);
                r.setCuissonMinutes(120);
                r.setConseils("Ne faites jamais bouillir la sauce après avoir ajouté le jaune d'œuf.");
            }, contenu(
                    List.of("1,2 kg de veau (épaule, tendron)", "2 carottes", "1 oignon piqué de clous de girofle",
                            "250 g de champignons", "20 cl de crème", "1 jaune d'œuf", "Bouquet garni"),
                    List.of("Couvrir la viande d'eau froide, porter à ébullition et écumer.",
                            "Ajouter les légumes et le bouquet garni, cuire 1 h 30 à petit feu.",
                            "Faire un roux avec le bouillon filtré, ajouter les champignons.",
                            "Hors du feu, lier avec la crème et le jaune d'œuf."),
                    List.of("Cocotte", "Fouet"),
                    List.of("Classique", "Mijoté", "Hiver"))));

            recettesTheo.add(creer("croque-monsieur.jpg", r -> {
                r.setTitre("Croque-monsieur");
                r.setDescription("Jambon, béchamel et fromage gratiné : le classique des cafés.");
                r.setCategorie(Categorie.PLAT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(2);
                r.setPreparationMinutes(10);
                r.setCuissonMinutes(10);
            }, contenu(
                    List.of("4 tranches de pain de mie", "2 tranches de jambon", "100 g d'emmental râpé",
                            "10 cl de béchamel", "Beurre"),
                    List.of("Beurrer le pain, garnir de jambon et d'un peu de fromage.",
                            "Refermer, napper de béchamel et couvrir de fromage.",
                            "Gratiner 10 minutes au four à 200 °C."),
                    List.of("Plaque de four"),
                    List.of("Rapide", "Fromage", "Classique"))));

            recettesTheo.add(creer("veloute-potimarron.jpg", r -> {
                r.setTitre("Velouté de potimarron");
                r.setDescription("Doux et réconfortant, la peau du potimarron se mange.");
                r.setCategorie(Categorie.SOUPE);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(15);
                r.setCuissonMinutes(30);
            }, contenu(
                    List.of("1 potimarron", "1 oignon", "1 pomme de terre", "1 L de bouillon de légumes",
                            "10 cl de crème", "Graines de courge"),
                    List.of("Couper le potimarron en cubes sans l'éplucher.",
                            "Faire revenir l'oignon, ajouter les légumes et le bouillon, cuire 25 minutes.",
                            "Mixer avec la crème et servir avec des graines grillées."),
                    List.of("Cocotte", "Mixeur plongeant"),
                    List.of("Végétarien", "Hiver", "Léger"))));

            recettesTheo.add(creer("oeufs-mimosa.jpg", r -> {
                r.setTitre("Œufs mimosa");
                r.setDescription("L'entrée de bistrot par excellence, jaune mayonnaise et ciboulette.");
                r.setCategorie(Categorie.ENTREE);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(15);
                r.setCuissonMinutes(10);
            }, contenu(
                    List.of("6 œufs", "3 c. à s. de mayonnaise", "1 c. à c. de moutarde", "Ciboulette", "Paprika"),
                    List.of("Cuire les œufs 10 minutes, les refroidir et les écaler.",
                            "Les couper en deux et écraser les jaunes avec la mayonnaise et la moutarde.",
                            "Garnir les blancs, parsemer de ciboulette et de paprika."),
                    List.of("Casserole", "Poche à douille"),
                    List.of("Classique", "Apéro"))));

            recettesTheo.add(creer("clafoutis.jpg", r -> {
                r.setTitre("Clafoutis aux cerises");
                r.setDescription("Avec les noyaux, comme dans le Limousin : ils parfument la pâte.");
                r.setCategorie(Categorie.DESSERT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(6);
                r.setPreparationMinutes(15);
                r.setCuissonMinutes(40);
            }, contenu(
                    List.of("500 g de cerises", "3 œufs", "80 g de farine", "80 g de sucre", "30 cl de lait",
                            "Beurre"),
                    List.of("Beurrer le plat et y répartir les cerises.",
                            "Mélanger œufs, sucre, farine puis lait.",
                            "Verser sur les cerises et cuire 40 minutes à 180 °C."),
                    List.of("Plat à gratin", "Fouet"),
                    List.of("Fruits", "Four", "Été"))));

            recettesTheo.add(creer("creme-brulee.jpg", r -> {
                r.setTitre("Crème brûlée");
                r.setDescription("Crème vanillée sous une fine croûte de sucre caramélisé.");
                r.setCategorie(Categorie.DESSERT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(6);
                r.setPreparationMinutes(15);
                r.setCuissonMinutes(45);
                r.setReposMinutes(180);
            }, contenu(
                    List.of("50 cl de crème", "6 jaunes d'œufs", "100 g de sucre", "1 gousse de vanille",
                            "Cassonade"),
                    List.of("Infuser la vanille dans la crème chaude.",
                            "Fouetter les jaunes et le sucre, verser la crème dessus.",
                            "Cuire au bain-marie 45 minutes à 100 °C puis refroidir 3 h.",
                            "Saupoudrer de cassonade et caraméliser au chalumeau."),
                    List.of("Ramequins", "Chalumeau"),
                    List.of("Classique", "Four"))));

            recettesTheo.add(creer("puree.jpg", r -> {
                r.setTitre("Purée maison");
                r.setDescription("Ma purée au beurre, pas encore assez lisse à mon goût.");
                r.setCategorie(Categorie.ACCOMPAGNEMENT);
                r.setEtat(EtatRecette.PRIVE);
                r.setPortions(4);
                r.setPreparationMinutes(15);
                r.setCuissonMinutes(25);
            }, contenu(
                    List.of("1 kg de pommes de terre", "100 g de beurre", "20 cl de lait", "Noix de muscade", "Sel"),
                    List.of("Cuire les pommes de terre épluchées 25 minutes dans l'eau salée.",
                            "Les écraser au presse-purée avec le beurre.",
                            "Ajouter le lait chaud petit à petit, assaisonner."),
                    List.of("Presse-purée"),
                    List.of("Classique", "Végétarien"))));

            recettesTheo.add(creer("chocolat-chaud.jpg", r -> {
                r.setTitre("Chocolat chaud épais");
                r.setDescription("À l'ancienne, épais et intense, comme dans les salons de thé.");
                r.setCategorie(Categorie.BOISSON);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(5);
                r.setCuissonMinutes(10);
            }, contenu(
                    List.of("150 g de chocolat noir", "50 cl de lait entier", "10 cl de crème", "1 c. à s. de sucre",
                            "1 c. à c. de maïzena"),
                    List.of("Chauffer le lait et la crème avec le sucre.",
                            "Ajouter le chocolat en morceaux et fouetter jusqu'à ce qu'il fonde.",
                            "Épaissir avec la maïzena délayée et laisser frémir 2 minutes."),
                    List.of("Casserole", "Fouet"),
                    List.of("Chocolat", "Hiver", "Goûter"))));

            recettesTheo.add(creer("pain-perdu.jpg", r -> {
                r.setTitre("Pain perdu");
                r.setDescription("La meilleure façon de finir le pain rassis.");
                r.setCategorie(Categorie.PETIT_DEJ_BRUNCH);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(10);
                r.setCuissonMinutes(10);
            }, contenu(
                    List.of("8 tranches de pain rassis", "2 œufs", "25 cl de lait", "2 c. à s. de sucre",
                            "1 sachet de sucre vanillé", "Beurre"),
                    List.of("Battre les œufs avec le lait et les sucres.",
                            "Tremper les tranches de pain dans le mélange.",
                            "Les dorer au beurre 2 minutes de chaque côté."),
                    List.of("Poêle"),
                    List.of("Brunch", "Goûter", "Antigaspi"))));
        });

        // ---------- Recettes d'Inès : 9 légères et gourmandes, 1 privée ----------
        var recettesInes = new ArrayList<Recette>();
        Connexion.enTantQue(ines, () -> {
            recettesInes.add(creer("lasagnes.jpg", r -> {
                r.setTitre("Lasagnes végétariennes");
                r.setDescription("Courgettes, épinards et ricotta entre les feuilles de pâte.");
                r.setCategorie(Categorie.PLAT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(6);
                r.setPreparationMinutes(30);
                r.setCuissonMinutes(45);
            }, contenu(
                    List.of("12 feuilles de lasagne", "2 courgettes", "300 g d'épinards", "250 g de ricotta",
                            "50 cl de sauce tomate", "150 g de mozzarella"),
                    List.of("Faire revenir les courgettes en dés et les épinards.",
                            "Mélanger les légumes avec la ricotta.",
                            "Alterner pâte, sauce tomate et légumes dans le plat.",
                            "Couvrir de mozzarella et cuire 45 minutes à 180 °C."),
                    List.of("Plat à gratin"),
                    List.of("Végétarien", "Italie", "Four"))));

            recettesInes.add(creer("risotto.jpg", r -> {
                r.setTitre("Risotto aux champignons");
                r.setDescription("Crémeux sans crème, grâce à l'amidon du riz.");
                r.setCategorie(Categorie.PLAT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(10);
                r.setCuissonMinutes(25);
                r.setConseils("Ajoutez le bouillon louche par louche et remuez souvent.");
            }, contenu(
                    List.of("300 g de riz arborio", "300 g de champignons", "1 échalote", "10 cl de vin blanc",
                            "1 L de bouillon de légumes", "50 g de parmesan", "30 g de beurre"),
                    List.of("Faire revenir l'échalote et les champignons.",
                            "Ajouter le riz, le nacrer 2 minutes puis déglacer au vin blanc.",
                            "Verser le bouillon chaud louche par louche pendant 18 minutes.",
                            "Hors du feu, ajouter le beurre et le parmesan."),
                    List.of("Sauteuse", "Louche"),
                    List.of("Végétarien", "Italie", "Fromage"))));

            recettesInes.add(creer("gaspacho.jpg", r -> {
                r.setTitre("Gaspacho");
                r.setDescription("Soupe froide de tomates et de légumes crus, pour les jours de chaleur.");
                r.setCategorie(Categorie.SOUPE);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(15);
                r.setCuissonMinutes(0);
                r.setReposMinutes(120);
            }, contenu(
                    List.of("1 kg de tomates mûres", "1 concombre", "1 poivron rouge", "1 gousse d'ail",
                            "3 c. à s. d'huile d'olive", "1 c. à s. de vinaigre de xérès"),
                    List.of("Couper tous les légumes en morceaux.", "Mixer avec l'huile et le vinaigre.",
                            "Laisser 2 h au réfrigérateur et servir très frais."),
                    List.of("Blender"),
                    List.of("Été", "Froid", "Léger"))));

            recettesInes.add(creer("carottes-rapees.jpg", r -> {
                r.setTitre("Carottes râpées au citron");
                r.setDescription("L'entrée la plus simple, relevée d'une vinaigrette au citron.");
                r.setCategorie(Categorie.ENTREE);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(10);
                r.setCuissonMinutes(0);
            }, contenu(
                    List.of("500 g de carottes", "1 citron", "3 c. à s. d'huile d'olive", "Persil", "Sel", "Poivre"),
                    List.of("Éplucher et râper les carottes.", "Préparer la vinaigrette au citron.",
                            "Mélanger et parsemer de persil."),
                    List.of("Râpe"),
                    List.of("Végétarien", "Rapide", "Léger"))));

            recettesInes.add(creer("cookies.jpg", r -> {
                r.setTitre("Cookies aux pépites de chocolat");
                r.setDescription("Croustillants au bord, fondants au cœur.");
                r.setCategorie(Categorie.DESSERT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(12);
                r.setPreparationMinutes(15);
                r.setCuissonMinutes(10);
                r.setConseils("Sortez-les du four encore mous : ils durcissent en refroidissant.");
            }, contenu(
                    List.of("200 g de farine", "100 g de beurre mou", "100 g de sucre roux", "1 œuf",
                            "150 g de pépites de chocolat", "1/2 sachet de levure"),
                    List.of("Mélanger le beurre et le sucre, ajouter l'œuf.",
                            "Incorporer la farine, la levure puis les pépites.",
                            "Former des boules sur la plaque et cuire 10 minutes à 180 °C."),
                    List.of("Plaque de four", "Saladier"),
                    List.of("Chocolat", "Goûter", "Four"))));

            recettesInes.add(creer("banana-bread.jpg", r -> {
                r.setTitre("Banana bread");
                r.setDescription("Le cake aux bananes bien mûres, parfait au petit déjeuner.");
                r.setCategorie(Categorie.PETIT_DEJ_BRUNCH);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(8);
                r.setPreparationMinutes(15);
                r.setCuissonMinutes(50);
            }, contenu(
                    List.of("3 bananes très mûres", "250 g de farine", "100 g de sucre", "2 œufs",
                            "80 g de beurre fondu", "1 sachet de levure", "Cannelle"),
                    List.of("Écraser les bananes à la fourchette.",
                            "Ajouter les œufs, le sucre et le beurre, puis la farine, la levure et la cannelle.",
                            "Verser dans un moule à cake et cuire 50 minutes à 170 °C."),
                    List.of("Moule à cake"),
                    List.of("Brunch", "Antigaspi", "Fruits"))));

            recettesInes.add(creer("smoothie.jpg", r -> {
                r.setTitre("Smoothie fraise-banane");
                r.setDescription("Le smoothie le plus simple, sans sucre ajouté.");
                r.setCategorie(Categorie.BOISSON);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(2);
                r.setPreparationMinutes(5);
                r.setCuissonMinutes(0);
            }, contenu(
                    List.of("250 g de fraises", "1 banane", "20 cl de lait", "1 yaourt nature"),
                    List.of("Laver et équeuter les fraises.", "Mixer tous les ingrédients.", "Servir aussitôt."),
                    List.of("Blender"),
                    List.of("Fruits", "Rapide", "Été"))));

            recettesInes.add(creer("legumes-rotis.jpg", r -> {
                r.setTitre("Légumes rôtis au four");
                r.setDescription("Une plaque de légumes de saison, rôtis à l'huile d'olive et au thym.");
                r.setCategorie(Categorie.ACCOMPAGNEMENT);
                r.setEtat(EtatRecette.PUBLIC);
                r.setPortions(4);
                r.setPreparationMinutes(15);
                r.setCuissonMinutes(40);
            }, contenu(
                    List.of("1 brocoli", "1 chou-fleur", "4 carottes", "500 g de pommes de terre grenaille",
                            "Huile d'olive", "Thym", "Sel"),
                    List.of("Couper les légumes en morceaux de même taille.",
                            "Les mélanger avec l'huile, le thym et le sel sur la plaque.",
                            "Rôtir 40 minutes à 200 °C en remuant à mi-cuisson."),
                    List.of("Plaque de four"),
                    List.of("Végétarien", "Four", "Léger"))));

            recettesInes.add(creer("tapenade.jpg", r -> {
                r.setTitre("Tapenade d'olives noires");
                r.setDescription("Pour l'apéritif, sur des toasts grillés. Encore à doser en câpres.");
                r.setCategorie(Categorie.APERITIF);
                r.setEtat(EtatRecette.PRIVE);
                r.setPortions(6);
                r.setPreparationMinutes(10);
                r.setCuissonMinutes(0);
            }, contenu(
                    List.of("200 g d'olives noires dénoyautées", "2 c. à s. de câpres", "2 filets d'anchois",
                            "1 gousse d'ail", "5 c. à s. d'huile d'olive"),
                    List.of("Mixer tous les ingrédients en ajoutant l'huile petit à petit.",
                            "Servir sur des toasts grillés."),
                    List.of("Mixeur"),
                    List.of("Apéro", "Provence", "Froid"))));
        });

        var houmous = recettesMalik.get(0).getId();
        var crepes = recettesCamille.get(0).getId();
        var ratatouille = recettesCamille.get(1).getId();
        var soupe = recettesCamille.get(2).getId();
        var tatin = recettesCamille.get(3).getId();
        var gratin = recettesCamille.get(5).getId();

        // ---------- Activité (vues, avis, commentaires, favoris) ----------
        // Une recette notée est figée : crêpes, ratatouille, soupe, tatin et houmous ; les autres restent modifiables.
        Connexion.enTantQue(lea, () -> {
            for (var id : List.of(crepes, ratatouille, soupe, tatin, houmous)) consultations.enregistrerVue(id);
            donnerAvis(crepes, 5, "Parfaites pour le goûter, les enfants ont adoré !");
            donnerAvis(ratatouille, 4, null);
            donnerAvis(tatin, 3, "Bonne, mais un peu trop caramélisée à mon goût.");
            donnerAvis(houmous, 5, "Bien meilleur que celui du commerce.");
            commenter(crepes, "On peut remplacer le lait par du lait d'avoine ?");
            // Commentaire supprimé : la ligne reste dans la discussion, sans son texte.
            commentaires.supprimer(ratatouille, commenter(ratatouille, "Message envoyé par erreur.").getId());
            favoris.ajouter(crepes);
            favoris.ajouter(houmous);
        });
        Connexion.enTantQue(malik, () -> {
            for (var id : List.of(crepes, soupe, gratin)) consultations.enregistrerVue(id);
            donnerAvis(crepes, 4, "Simple et efficace.");
            donnerAvis(soupe, 2, "Trop salée pour moi, j'ai dû rallonger avec de l'eau.");
            commenter(soupe, "Quel fromage conseilles-tu à la place du comté ?");
            favoris.ajouter(gratin);
        });
        Connexion.enTantQue(camille, () -> {
            consultations.enregistrerVue(houmous);
            donnerAvis(houmous, 4, "Très bon, j'ajouterais un peu de cumin.");
            commenter(crepes, "Oui, ça marche très bien avec du lait d'avoine !"); // réponse sur sa propre recette
            commenter(soupe, "Un gruyère ou un emmental font très bien l'affaire.");
            favoris.ajouter(crepes); // sa propre recette : permis
        });

        // ---------- Foule : 30 personnes de plus qui regardent, notent, commentent et aiment ----------
        var activite = ActiviteJeuEssai.lire();
        var foule = activite.personnes().stream()
                .map(pseudo -> inscrire(pseudo, slug(pseudo) + "@mijote.test", MOT_DE_PASSE_COURT)).toList();
        var toutes = Stream.of(remplissage, recettesMalik, recettesCamille, recettesSofia, recettesTheo, recettesInes)
                .flatMap(List::stream).toList();
        var publiques = toutes.stream().filter(recette -> recette.getEtat() == EtatRecette.PUBLIC)
                .sorted(Comparator.comparing(Recette::getDatePublication).reversed()).toList();
        for (int i = 0; i < publiques.size(); i++) animer(publiques.get(i).getId(), foule, activite, i < RECETTES_A_LA_UNE);

        LOG.info("Jeu d'essai créé : {} personnes, {} recettes (voir init/JeuEssai pour les comptes).",
                6 + foule.size(), toutes.size());
    }

    /** Recette courte du remplissage : sans photo, conseil, repos ni ustensile. */
    private record Courte(String titre, String description, Categorie categorie, EtatRecette etat, int portions,
            int preparation, int cuisson, List<String> ingredients, List<String> etapes, List<String> tags) {}

    /** Recettes courtes de la personne connectée, dans l'ordre donné. */
    private List<Recette> creerCourtes(List<Courte> courtes) {
        return courtes.stream().map(c -> creer(photoDe(c.titre()), r -> {
            r.setTitre(c.titre());
            r.setDescription(c.description());
            r.setCategorie(c.categorie());
            r.setEtat(c.etat());
            r.setPortions(c.portions());
            r.setPreparationMinutes(c.preparation());
            r.setCuissonMinutes(c.cuisson());
        }, contenu(c.ingredients(), c.etapes(), null, c.tags()))).toList();
    }

    /** Photo d'une recette courte : jeu-essai/<slug du titre>.jpg si le fichier existe, sinon pas d'image. */
    private static String photoDe(String titre) {
        var fichier = slug(titre) + ".jpg";
        return FichierJeuEssai.existe(fichier) ? fichier : null;
    }

    /** « Île flottante » → « ile-flottante » : nom de la photo d'une recette, mail d'une personne de la foule. */
    private static String slug(String texte) {
        var sansAccents = Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sansAccents.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }

    /**
     * Activité au hasard sur une recette publique : chaque personne de la foule qui la regarde peut aussi la noter,
     * la commenter ou la mettre en favori. La foule n'a aucune recette : jamais d'avis sur la sienne.
     */
    private void animer(Long recetteId, List<Personne> foule, ActiviteJeuEssai activite, boolean aLaUne) {
        var visiteurs = new ArrayList<>(foule);
        Collections.shuffle(visiteurs, hasardActivite);
        int nombreVues = aLaUne ? 10 + hasardActivite.nextInt(16) : hasardActivite.nextInt(13);
        var probas = aLaUne ? PROBAS_A_LA_UNE : PROBAS_AUTRES;
        for (var visiteur : visiteurs.subList(0, nombreVues)) {
            Connexion.enTantQue(visiteur, () -> {
                consultations.enregistrerVue(recetteId);
                if (tirer(probas.avis())) {
                    int etoiles = auHasard(ETOILES);
                    donnerAvis(recetteId, etoiles, tirer(0.5) ? auHasard(activite.avis().get(etoiles)) : null);
                }
                if (tirer(probas.commentaire())) commenter(recetteId, auHasard(activite.commentaires()));
                if (tirer(probas.favori())) favoris.ajouter(recetteId);
            });
        }
    }

    private boolean tirer(double probabilite) {
        return hasardActivite.nextDouble() < probabilite;
    }

    private <T> T auHasard(List<T> choix) {
        return choix.get(hasardActivite.nextInt(choix.size()));
    }

    private Personne inscrire(String pseudo, String adresseMail, String motDePasse) {
        var dto = new PersonneInscriptionDto();
        dto.setPseudo(pseudo);
        dto.setAdresseMail(adresseMail);
        dto.setMotDePasse(motDePasse);
        return inscriptions.inscrire(dto);
    }

    private void avatar(Personne personne, String fichier) {
        var img = images.envoyer(FichierJeuEssai.lire(fichier));
        personnes.updateWith(personne.getId(), p -> p.setImg(img));
    }

    /** Recette de la personne connectée, avec sa photo (null = sans image). */
    private Recette creer(String photo, Consumer<Recette> champs, RecetteService.Contenu contenu) {
        Img img = photo == null ? null : images.envoyer(FichierJeuEssai.lire(photo));
        Supplier<Recette> assembler = () -> {
            var recette = new Recette();
            champs.accept(recette);
            recette.setImg(img);
            if (recette.getEtat() == EtatRecette.PUBLIC) recette.setDatePublication(publicationSuivante());
            return recette;
        };
        return recettes.createWith(assembler, avecNombreDeTagsAuHasard(contenu));
    }

    /** 0 à 10 tags tirés au hasard : ceux de la recette d'abord (null = aucun), puis des tags communs, sans doublon. */
    private RecetteService.Contenu avecNombreDeTagsAuHasard(RecetteService.Contenu contenu) {
        var propres = contenu.tags() == null ? List.<String>of() : contenu.tags();
        var communs = new ArrayList<>(TAGS_COMMUNS);
        Collections.shuffle(communs, hasardTags);
        var tags = Stream.concat(propres.stream(), communs.stream().filter(tag -> !propres.contains(tag)))
                .limit(hasardTags.nextInt(TAGS_MAX + 1)).toList();
        return new RecetteService.Contenu(contenu.ingredients(), contenu.etapes(), contenu.ustensiles(), tags);
    }

    /**
     * Date de publication de la recette publique suivante : quelques jours après la précédente, jamais dans le futur.
     * Le service garde une date déjà fixée (il ne la met à maintenant que si elle est vide).
     */
    private Instant publicationSuivante() {
        var ecart = Duration.ofDays(1 + hasard.nextInt(ECART_MAX_JOURS)).plusHours(hasard.nextInt(24));
        publication = publication.plus(ecart);
        return publication.isAfter(maintenant) ? maintenant : publication;
    }

    /** Listes de textes → éléments de recette ; les étapes sont numérotées dans l'ordre donné. null = liste absente. */
    private static RecetteService.Contenu contenu(List<String> ingredients, List<String> etapes,
            List<String> ustensiles, List<String> tags) {
        var listeEtapes = new ArrayList<Etape>();
        for (int i = 0; i < etapes.size(); i++) {
            var etape = new Etape();
            etape.setOrdre(i + 1);
            etape.setTexte(etapes.get(i));
            listeEtapes.add(etape);
        }
        return new RecetteService.Contenu(
                elements(ingredients, texte -> { var e = new Ingredient(); e.setTexte(texte); return e; }),
                listeEtapes,
                elements(ustensiles, texte -> { var e = new Ustensile(); e.setTexte(texte); return e; }),
                tags);
    }

    private static <E> List<E> elements(List<String> textes, Function<String, E> creer) {
        return textes == null ? null : new ArrayList<>(textes.stream().map(creer).toList());
    }

    private void donnerAvis(Long recetteId, int etoiles, String texte) {
        var nouvel = new Avis();
        nouvel.setEtoiles(etoiles);
        nouvel.setTexte(texte);
        avis.donner(recetteId, nouvel);
    }

    private Commentaire commenter(Long recetteId, String texte) {
        var commentaire = new Commentaire();
        commentaire.setTexte(texte);
        return commentaires.publier(recetteId, commentaire);
    }

    // ---------- Données du remplissage (recettes courtes) ----------

    private static final List<Courte> COURTES_SOFIA = List.of(
            new Courte("Poulet tikka masala", "Poulet mariné au yaourt et aux épices, sauce tomate crémeuse.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 4, 20, 30,
                    List.of("600 g de blancs de poulet", "1 yaourt nature", "2 c. à s. de garam masala",
                            "400 g de tomates concassées", "20 cl de crème"),
                    List.of("Mariner le poulet en morceaux dans le yaourt et les épices.",
                            "Le saisir, ajouter les tomates et laisser mijoter 20 minutes.",
                            "Finir avec la crème et servir avec du riz."),
                    List.of("Monde", "Épicé")),
            new Courte("Bibimbap", "Bol de riz coréen garni de légumes sautés, de bœuf et d'un œuf.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 2, 25, 15,
                    List.of("300 g de riz", "200 g de bœuf émincé", "1 carotte", "Épinards", "2 œufs",
                            "Pâte de piment gochujang"),
                    List.of("Cuire le riz.", "Sauter séparément le bœuf et chaque légume.",
                            "Disposer sur le riz, ajouter un œuf au plat et la pâte de piment."),
                    List.of("Asie", "Monde")),
            new Courte("Ramen au porc", "Bouillon parfumé, nouilles, porc et œuf mollet.",
                    Categorie.SOUPE, EtatRecette.PUBLIC, 2, 20, 40,
                    List.of("1 L de bouillon de volaille", "200 g de nouilles ramen", "200 g de poitrine de porc",
                            "2 œufs", "Sauce soja", "Oignon nouveau"),
                    List.of("Faire mijoter le bouillon avec la sauce soja.", "Cuire les œufs 6 minutes et le porc.",
                            "Cuire les nouilles, dresser et verser le bouillon chaud."),
                    List.of("Asie", "Hiver")),
            new Courte("Nems au porc", "Rouleaux frits croustillants à tremper dans la sauce nuoc-mâm.",
                    Categorie.APERITIF, EtatRecette.PUBLIC, 6, 40, 15,
                    List.of("20 galettes de riz", "300 g de porc haché", "50 g de vermicelles", "1 carotte",
                            "Champignons noirs"),
                    List.of("Mélanger la farce.", "Rouler la farce dans les galettes humidifiées.",
                            "Frire les nems jusqu'à ce qu'ils soient dorés."),
                    List.of("Asie", "Apéro")),
            new Courte("Samoussas aux légumes", "Triangles croustillants farcis de pommes de terre et petits pois.",
                    Categorie.APERITIF, EtatRecette.PUBLIC, 6, 30, 20,
                    List.of("10 feuilles de brick", "2 pommes de terre", "100 g de petits pois", "1 oignon", "Curry"),
                    List.of("Cuire et écraser les pommes de terre avec les petits pois et l'oignon.",
                            "Plier la farce en triangles dans les feuilles de brick.", "Cuire 20 minutes au four."),
                    List.of("Végétarien", "Apéro")),
            new Courte("Tajine de poulet aux citrons confits", "Poulet fondant, olives vertes et citrons confits.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 4, 20, 60,
                    List.of("1 poulet en morceaux", "2 citrons confits", "100 g d'olives vertes", "2 oignons",
                            "Gingembre", "Safran"),
                    List.of("Dorer le poulet avec les oignons et les épices.",
                            "Ajouter un verre d'eau, couvrir et cuire 45 minutes.",
                            "Ajouter citrons et olives 15 minutes avant la fin."),
                    List.of("Orient", "Mijoté")),
            new Courte("Couscous aux légumes", "Semoule, pois chiches et légumes dans un bouillon épicé.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 6, 30, 50,
                    List.of("500 g de semoule", "2 courgettes", "3 carottes", "1 navet", "250 g de pois chiches",
                            "Ras el hanout"),
                    List.of("Cuire les légumes dans le bouillon épicé 45 minutes.",
                            "Préparer la semoule à la vapeur ou à l'eau bouillante.",
                            "Servir la semoule avec les légumes et le bouillon."),
                    List.of("Végétarien", "Orient")),
            new Courte("Chili con carne", "Bœuf haché, haricots rouges et épices, mijotés longuement.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 6, 15, 60,
                    List.of("500 g de bœuf haché", "500 g de haricots rouges", "800 g de tomates concassées",
                            "2 oignons", "Cumin", "Piment"),
                    List.of("Faire revenir les oignons et la viande.", "Ajouter tomates, épices et haricots.",
                            "Laisser mijoter 1 h à feu doux."),
                    List.of("Monde", "Épicé", "Mijoté")),
            new Courte("Tacos au porc", "Petites tortillas garnies de porc mariné et d'ananas.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 4, 20, 15,
                    List.of("12 tortillas de maïs", "500 g d'échine de porc", "1/4 d'ananas", "1 oignon rouge",
                            "Coriandre", "Citron vert"),
                    List.of("Mariner le porc émincé avec les épices.", "Le saisir à feu vif avec l'ananas.",
                            "Garnir les tortillas chaudes, ajouter oignon, coriandre et citron."),
                    List.of("Monde", "Rapide")),
            new Courte("Paella", "Riz au safran, poulet, fruits de mer et poivron.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 6, 30, 40,
                    List.of("400 g de riz rond", "4 cuisses de poulet", "300 g de moules", "12 crevettes",
                            "1 poivron", "Safran"),
                    List.of("Dorer le poulet dans la poêle à paella.", "Ajouter le riz, le safran et le bouillon.",
                            "Disposer les fruits de mer et cuire sans remuer 20 minutes."),
                    List.of("Monde", "Été")),
            new Courte("Moussaka", "Aubergines, viande hachée et béchamel gratinée.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 6, 40, 45,
                    List.of("3 aubergines", "500 g d'agneau haché", "400 g de tomates", "50 cl de béchamel",
                            "Cannelle"),
                    List.of("Griller les tranches d'aubergine.", "Cuire la viande avec les tomates et la cannelle.",
                            "Monter en couches, napper de béchamel et cuire 45 minutes."),
                    List.of("Monde", "Four")),
            new Courte("Salade grecque", "Tomates, concombre, feta et olives de Kalamata.",
                    Categorie.ENTREE, EtatRecette.PUBLIC, 4, 15, 0,
                    List.of("4 tomates", "1 concombre", "200 g de feta", "1 oignon rouge", "Olives noires", "Origan"),
                    List.of("Couper les légumes en gros morceaux.", "Ajouter la feta, les olives et l'origan.",
                            "Arroser d'huile d'olive."),
                    List.of("Végétarien", "Été", "Froid")),
            new Courte("Tzatziki", "Yaourt grec, concombre râpé, ail et menthe.",
                    Categorie.APERITIF, EtatRecette.PUBLIC, 4, 10, 0,
                    List.of("400 g de yaourt grec", "1 concombre", "1 gousse d'ail", "Menthe", "Huile d'olive"),
                    List.of("Râper et égoutter le concombre.", "Mélanger avec le yaourt, l'ail et la menthe."),
                    List.of("Végétarien", "Apéro", "Froid")),
            new Courte("Soupe pho", "Bouillon vietnamien au bœuf, nouilles de riz et herbes fraîches.",
                    Categorie.SOUPE, EtatRecette.PUBLIC, 4, 20, 120,
                    List.of("1,5 L de bouillon de bœuf", "300 g de nouilles de riz", "300 g de bœuf très fin",
                            "Anis étoilé", "Basilic thaï", "Pousses de soja"),
                    List.of("Infuser le bouillon avec l'anis et le gingembre 2 h.",
                            "Cuire les nouilles et les répartir dans les bols.",
                            "Ajouter le bœuf cru et verser le bouillon bouillant."),
                    List.of("Asie", "Hiver")),
            new Courte("Riz cantonais", "Riz sauté aux œufs, petits pois et jambon.",
                    Categorie.ACCOMPAGNEMENT, EtatRecette.PUBLIC, 4, 10, 10,
                    List.of("400 g de riz cuit de la veille", "3 œufs", "150 g de petits pois", "100 g de jambon",
                            "Sauce soja"),
                    List.of("Brouiller les œufs au wok.", "Ajouter le riz, les petits pois et le jambon.",
                            "Assaisonner de sauce soja."),
                    List.of("Asie", "Rapide", "Antigaspi")),
            new Courte("Mochis à la fraise", "Petites boules de pâte de riz gluant fourrées d'une fraise.",
                    Categorie.DESSERT, EtatRecette.PUBLIC, 8, 30, 5,
                    List.of("150 g de farine de riz gluant", "50 g de sucre", "15 cl d'eau", "8 fraises",
                            "Fécule de maïs"),
                    List.of("Mélanger farine, sucre et eau, cuire au micro-ondes en remuant.",
                            "Étaler la pâte sur la fécule.", "Envelopper chaque fraise d'un disque de pâte."),
                    List.of("Asie", "Fruits")),
            new Courte("Pastéis de nata", "Flans portugais à la crème dans une pâte feuilletée.",
                    Categorie.DESSERT, EtatRecette.PUBLIC, 12, 30, 15,
                    List.of("1 pâte feuilletée", "4 jaunes d'œufs", "25 cl de lait", "100 g de sucre", "Cannelle"),
                    List.of("Foncer les moules de pâte.", "Cuire la crème jusqu'à ce qu'elle épaississe.",
                            "Remplir et cuire 15 minutes à four très chaud."),
                    List.of("Monde", "Four")),
            new Courte("Thé à la menthe", "Thé vert à la menthe fraîche, servi très sucré.",
                    Categorie.BOISSON, EtatRecette.PUBLIC, 4, 5, 5,
                    List.of("2 c. à s. de thé vert", "1 bouquet de menthe", "Sucre", "1 L d'eau"),
                    List.of("Rincer le thé à l'eau bouillante.", "Ajouter menthe, sucre et eau, laisser infuser.",
                            "Servir en versant de haut."),
                    List.of("Orient", "Rapide")),
            new Courte("Shakshuka", "Œufs pochés dans une sauce tomate aux poivrons et au cumin.",
                    Categorie.PETIT_DEJ_BRUNCH, EtatRecette.PUBLIC, 2, 10, 25,
                    List.of("4 œufs", "400 g de tomates concassées", "1 poivron", "1 oignon", "Cumin", "Paprika"),
                    List.of("Faire revenir oignon et poivron.", "Ajouter tomates et épices, laisser réduire.",
                            "Creuser des puits, y casser les œufs et couvrir 8 minutes."),
                    List.of("Végétarien", "Brunch", "Orient")),
            new Courte("Churros", "Beignets en bâtonnets roulés dans le sucre, encore à améliorer.",
                    Categorie.DESSERT, EtatRecette.PRIVE, 4, 15, 15,
                    List.of("250 g de farine", "25 cl d'eau", "1 pincée de sel", "Sucre", "Huile de friture"),
                    List.of("Verser la farine dans l'eau bouillante salée et mélanger.",
                            "Pousser la pâte à la poche dans l'huile chaude.", "Rouler les churros dans le sucre."),
                    List.of("Monde", "Goûter")));

    private static final List<Courte> COURTES_THEO = List.of(
            new Courte("Steak frites", "Le classique : pièce de bœuf saisie et frites maison.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 2, 20, 25,
                    List.of("2 steaks", "800 g de pommes de terre", "Beurre", "Huile de friture", "Sel"),
                    List.of("Tailler les frites et les cuire deux fois dans l'huile.",
                            "Saisir les steaks au beurre selon la cuisson voulue.", "Servir aussitôt."),
                    List.of("Classique", "Rapide")),
            new Courte("Hachis parmentier", "Viande hachée sous une couche de purée gratinée.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 6, 30, 30,
                    List.of("600 g de bœuf haché", "1 kg de pommes de terre", "2 oignons", "20 cl de lait",
                            "Gruyère râpé"),
                    List.of("Préparer une purée.", "Faire revenir la viande avec les oignons.",
                            "Monter le plat, couvrir de fromage et gratiner 30 minutes."),
                    List.of("Classique", "Four", "Hiver")),
            new Courte("Pot-au-feu", "Bœuf et légumes cuits longuement dans leur bouillon.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 6, 30, 210,
                    List.of("1,5 kg de bœuf (plat de côtes, gîte)", "4 carottes", "4 poireaux", "2 navets",
                            "Os à moelle", "Bouquet garni"),
                    List.of("Démarrer la viande à l'eau froide et écumer.", "Laisser frémir 2 h.",
                            "Ajouter les légumes et cuire encore 1 h 30."),
                    List.of("Classique", "Hiver", "Mijoté")),
            new Courte("Coq au vin", "Volaille mijotée au vin rouge, lardons et champignons.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 6, 30, 120,
                    List.of("1 coq en morceaux", "75 cl de vin rouge", "200 g de lardons", "250 g de champignons",
                            "12 petits oignons"),
                    List.of("Faire mariner la volaille dans le vin.", "Dorer les morceaux avec les lardons.",
                            "Mouiller avec la marinade et mijoter 2 h."),
                    List.of("Classique", "Mijoté")),
            new Courte("Navarin d'agneau", "Ragoût d'agneau aux légumes nouveaux.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 6, 30, 90,
                    List.of("1,2 kg d'épaule d'agneau", "Carottes nouvelles", "Navets nouveaux", "Petits pois",
                            "Pommes de terre grenaille"),
                    List.of("Dorer l'agneau en morceaux.", "Mouiller, ajouter le bouquet garni et cuire 1 h.",
                            "Ajouter les légumes et cuire encore 30 minutes."),
                    List.of("Classique", "Mijoté")),
            new Courte("Gratin de chou-fleur", "Chou-fleur nappé de béchamel et gratiné.",
                    Categorie.ACCOMPAGNEMENT, EtatRecette.PUBLIC, 4, 15, 30,
                    List.of("1 chou-fleur", "50 cl de béchamel", "100 g d'emmental râpé", "Muscade"),
                    List.of("Cuire le chou-fleur en bouquets 10 minutes.", "Le napper de béchamel et de fromage.",
                            "Gratiner 20 minutes au four."),
                    List.of("Végétarien", "Four", "Fromage")),
            new Courte("Poireaux vinaigrette", "Poireaux tendres et vinaigrette moutardée.",
                    Categorie.ENTREE, EtatRecette.PUBLIC, 4, 10, 20,
                    List.of("8 poireaux", "1 c. à s. de moutarde", "3 c. à s. d'huile", "1 c. à s. de vinaigre",
                            "1 œuf dur"),
                    List.of("Cuire les blancs de poireaux à l'eau salée.", "Préparer la vinaigrette.",
                            "Napper les poireaux tièdes et parsemer d'œuf haché."),
                    List.of("Végétarien", "Classique")),
            new Courte("Terrine de campagne", "Terrine de porc aux herbes, à préparer deux jours avant.",
                    Categorie.ENTREE, EtatRecette.PUBLIC, 10, 30, 120,
                    List.of("500 g d'échine de porc", "300 g de foie de volaille", "200 g de lard",
                            "2 échalotes", "Cognac"),
                    List.of("Hacher les viandes et mélanger avec l'assaisonnement.",
                            "Tasser dans la terrine et cuire 2 h au bain-marie.", "Laisser reposer 48 h au frais."),
                    List.of("Classique", "Four")),
            new Courte("Soupe poireaux pommes de terre", "La soupe de tous les jours, simple et douce.",
                    Categorie.SOUPE, EtatRecette.PUBLIC, 4, 15, 30,
                    List.of("3 poireaux", "3 pommes de terre", "1 L d'eau", "Beurre", "Crème"),
                    List.of("Faire suer les poireaux dans le beurre.", "Ajouter les pommes de terre et l'eau.",
                            "Cuire 25 minutes puis mixer avec un peu de crème."),
                    List.of("Végétarien", "Hiver", "Léger")),
            new Courte("Bouillabaisse", "Soupe de poissons de roche marseillaise et sa rouille.",
                    Categorie.SOUPE, EtatRecette.PUBLIC, 6, 40, 40,
                    List.of("1,5 kg de poissons de roche", "4 tomates", "2 oignons", "Fenouil", "Safran",
                            "Pain grillé"),
                    List.of("Faire revenir les légumes, ajouter les tomates et le safran.",
                            "Ajouter les poissons et l'eau bouillante, cuire à gros bouillons.",
                            "Servir le bouillon sur le pain avec la rouille, puis les poissons."),
                    List.of("Provence", "Classique")),
            new Courte("Tarte au citron meringuée", "Crème de citron acidulée sous une meringue dorée.",
                    Categorie.DESSERT, EtatRecette.PUBLIC, 8, 40, 30,
                    List.of("1 pâte sablée", "4 citrons", "4 œufs", "150 g de sucre", "80 g de beurre"),
                    List.of("Cuire la pâte à blanc.", "Préparer la crème au citron et la verser sur la pâte.",
                            "Couvrir de meringue et dorer au four."),
                    List.of("Classique", "Four")),
            new Courte("Île flottante", "Blancs en neige pochés sur une crème anglaise.",
                    Categorie.DESSERT, EtatRecette.PUBLIC, 6, 20, 15,
                    List.of("6 œufs", "50 cl de lait", "120 g de sucre", "1 gousse de vanille", "Caramel"),
                    List.of("Préparer la crème anglaise avec les jaunes.", "Pocher les blancs montés en neige.",
                            "Servir sur la crème, nappé de caramel."),
                    List.of("Classique")),
            new Courte("Profiteroles", "Choux garnis de glace vanille, sauce chocolat chaude.",
                    Categorie.DESSERT, EtatRecette.PUBLIC, 6, 40, 25,
                    List.of("125 g de farine", "4 œufs", "100 g de beurre", "Glace vanille", "150 g de chocolat"),
                    List.of("Préparer la pâte à choux et pocher les choux.", "Cuire 25 minutes à 180 °C.",
                            "Garnir de glace et napper de chocolat fondu."),
                    List.of("Chocolat", "Classique")),
            new Courte("Riz au lait", "Riz rond cuit lentement dans le lait vanillé.",
                    Categorie.DESSERT, EtatRecette.PUBLIC, 6, 5, 45,
                    List.of("150 g de riz rond", "1 L de lait", "100 g de sucre", "1 gousse de vanille"),
                    List.of("Cuire le riz dans le lait vanillé à feu très doux.", "Ajouter le sucre en fin de cuisson.",
                            "Servir tiède ou froid."),
                    List.of("Classique", "Goûter")),
            new Courte("Far breton", "Flan épais aux pruneaux, spécialité bretonne.",
                    Categorie.DESSERT, EtatRecette.PUBLIC, 8, 15, 45,
                    List.of("200 g de farine", "4 œufs", "75 cl de lait", "150 g de sucre", "200 g de pruneaux"),
                    List.of("Mélanger farine, sucre, œufs puis lait.", "Verser sur les pruneaux.",
                            "Cuire 45 minutes à 200 °C."),
                    List.of("Classique", "Four")),
            new Courte("Croissants maison", "Pâte levée feuilletée, pour un dimanche patient.",
                    Categorie.PETIT_DEJ_BRUNCH, EtatRecette.PUBLIC, 12, 60, 20,
                    List.of("500 g de farine", "250 g de beurre de tourage", "20 g de levure", "60 g de sucre",
                            "25 cl de lait"),
                    List.of("Préparer la détrempe et la laisser reposer.", "Incorporer le beurre en trois tours.",
                            "Façonner, laisser lever puis cuire 20 minutes."),
                    List.of("Brunch", "Four")),
            new Courte("Omelette aux fines herbes", "Baveuse, prête en cinq minutes.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 1, 5, 5,
                    List.of("3 œufs", "Ciboulette", "Persil", "Cerfeuil", "Beurre"),
                    List.of("Battre les œufs avec les herbes ciselées.", "Cuire au beurre en remuant puis plier."),
                    List.of("Végétarien", "Rapide")),
            new Courte("Vin chaud", "Vin rouge épicé à l'orange, pour les soirs d'hiver.",
                    Categorie.BOISSON, EtatRecette.PUBLIC, 6, 10, 15,
                    List.of("75 cl de vin rouge", "1 orange", "1 bâton de cannelle", "2 clous de girofle",
                            "80 g de sucre"),
                    List.of("Chauffer le vin avec le sucre et les épices sans bouillir.",
                            "Ajouter l'orange en rondelles et laisser infuser 10 minutes."),
                    List.of("Hiver")),
            new Courte("Gougères", "Choux au fromage, à servir tièdes à l'apéritif.",
                    Categorie.APERITIF, EtatRecette.PUBLIC, 6, 20, 25,
                    List.of("125 g de farine", "4 œufs", "100 g de beurre", "150 g de comté râpé"),
                    List.of("Préparer une pâte à choux et y ajouter le fromage.", "Pocher de petites boules.",
                            "Cuire 25 minutes à 190 °C."),
                    List.of("Apéro", "Fromage", "Four")),
            new Courte("Pommes de terre sautées", "Dorées à la poêle avec ail et persil, réglage en cours.",
                    Categorie.ACCOMPAGNEMENT, EtatRecette.PRIVE, 4, 10, 25,
                    List.of("1 kg de pommes de terre", "2 gousses d'ail", "Persil", "Graisse de canard"),
                    List.of("Couper les pommes de terre en dés.", "Les dorer à la poêle 25 minutes.",
                            "Ajouter ail et persil hachés en fin de cuisson."),
                    List.of("Classique")));

    private static final List<Courte> COURTES_INES = List.of(
            new Courte("Buddha bowl", "Bol complet : céréales, légumes rôtis, pois chiches et sauce tahini.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 2, 20, 25,
                    List.of("150 g de quinoa", "1 patate douce", "200 g de pois chiches", "1 avocat", "Chou rouge",
                            "Tahini"),
                    List.of("Cuire le quinoa.", "Rôtir la patate douce et les pois chiches.",
                            "Disposer le tout dans des bols avec la sauce tahini."),
                    List.of("Végétarien", "Léger")),
            new Courte("Salade de quinoa", "Quinoa, légumes croquants et vinaigrette au citron.",
                    Categorie.ENTREE, EtatRecette.PUBLIC, 4, 15, 15,
                    List.of("200 g de quinoa", "1 concombre", "Tomates cerises", "1 poivron", "1 citron", "Menthe"),
                    List.of("Cuire et refroidir le quinoa.", "Couper les légumes.",
                            "Mélanger avec la vinaigrette au citron et la menthe."),
                    List.of("Végétarien", "Été", "Léger")),
            new Courte("Poke bowl au saumon", "Riz vinaigré, saumon cru, avocat et edamame.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 2, 20, 15,
                    List.of("200 g de riz à sushi", "250 g de saumon frais", "1 avocat", "100 g d'edamame",
                            "Sauce soja", "Sésame"),
                    List.of("Cuire et vinaigrer le riz.", "Couper le saumon et l'avocat en dés.",
                            "Garnir les bols et assaisonner."),
                    List.of("Asie", "Léger")),
            new Courte("Galettes de légumes", "Galettes croustillantes de courgette et de carotte.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 4, 15, 15,
                    List.of("2 courgettes", "2 carottes", "2 œufs", "50 g de farine", "Persil"),
                    List.of("Râper et presser les légumes.", "Mélanger avec les œufs et la farine.",
                            "Cuire des galettes à la poêle 3 minutes par face."),
                    List.of("Végétarien", "Antigaspi")),
            new Courte("Dahl de lentilles corail", "Lentilles fondantes au lait de coco et aux épices.",
                    Categorie.PLAT, EtatRecette.PUBLIC, 4, 10, 25,
                    List.of("250 g de lentilles corail", "40 cl de lait de coco", "1 oignon", "Curcuma",
                            "Gingembre", "Coriandre"),
                    List.of("Faire revenir l'oignon et les épices.", "Ajouter les lentilles, le lait de coco et l'eau.",
                            "Cuire 20 minutes en remuant."),
                    List.of("Végétarien", "Monde", "Épicé")),
            new Courte("Soupe de lentilles", "Soupe épaisse et nourrissante au cumin.",
                    Categorie.SOUPE, EtatRecette.PUBLIC, 4, 10, 30,
                    List.of("200 g de lentilles vertes", "1 carotte", "1 oignon", "1 L de bouillon", "Cumin"),
                    List.of("Faire revenir l'oignon et la carotte.", "Ajouter lentilles, bouillon et cumin.",
                            "Cuire 30 minutes puis mixer à moitié."),
                    List.of("Végétarien", "Hiver")),
            new Courte("Velouté de brocoli", "Vert et léger, relevé d'un peu de fromage frais.",
                    Categorie.SOUPE, EtatRecette.PUBLIC, 4, 10, 20,
                    List.of("1 brocoli", "1 pomme de terre", "1 oignon", "75 cl de bouillon", "Fromage frais"),
                    List.of("Cuire les légumes dans le bouillon 20 minutes.", "Mixer avec le fromage frais."),
                    List.of("Végétarien", "Léger")),
            new Courte("Houmous de betterave", "Houmous rose vif, plus doux que le classique.",
                    Categorie.APERITIF, EtatRecette.PUBLIC, 6, 10, 0,
                    List.of("250 g de pois chiches", "1 betterave cuite", "2 c. à s. de tahini", "1 citron",
                            "1 gousse d'ail"),
                    List.of("Mixer tous les ingrédients.", "Ajuster avec un filet d'huile d'olive."),
                    List.of("Végétarien", "Apéro", "Froid")),
            new Courte("Bâtonnets de légumes sauce yaourt", "Crudités à tremper dans une sauce aux herbes.",
                    Categorie.APERITIF, EtatRecette.PUBLIC, 4, 15, 0,
                    List.of("2 carottes", "1 concombre", "1 poivron", "200 g de yaourt", "Ciboulette"),
                    List.of("Tailler les légumes en bâtonnets.", "Mélanger le yaourt avec les herbes."),
                    List.of("Végétarien", "Apéro", "Léger")),
            new Courte("Porridge aux fruits rouges", "Flocons d'avoine crémeux et fruits rouges.",
                    Categorie.PETIT_DEJ_BRUNCH, EtatRecette.PUBLIC, 2, 5, 10,
                    List.of("80 g de flocons d'avoine", "40 cl de lait", "150 g de fruits rouges", "Miel"),
                    List.of("Cuire les flocons dans le lait 5 minutes en remuant.",
                            "Servir avec les fruits rouges et le miel."),
                    List.of("Brunch", "Fruits", "Rapide")),
            new Courte("Granola maison", "Flocons, noix et miel dorés au four.",
                    Categorie.PETIT_DEJ_BRUNCH, EtatRecette.PUBLIC, 10, 10, 25,
                    List.of("300 g de flocons d'avoine", "100 g de noix", "80 g de miel", "3 c. à s. d'huile",
                            "Raisins secs"),
                    List.of("Mélanger flocons, noix, miel et huile.", "Étaler et cuire 25 minutes en remuant.",
                            "Ajouter les raisins une fois refroidi."),
                    List.of("Brunch", "Four")),
            new Courte("Muffins aux myrtilles", "Moelleux et pleins de fruits.",
                    Categorie.DESSERT, EtatRecette.PUBLIC, 12, 15, 20,
                    List.of("250 g de farine", "125 g de sucre", "2 œufs", "12 cl de lait", "80 g de beurre",
                            "150 g de myrtilles"),
                    List.of("Mélanger les ingrédients secs, puis les liquides.", "Ajouter les myrtilles.",
                            "Remplir les moules et cuire 20 minutes."),
                    List.of("Goûter", "Fruits", "Four")),
            new Courte("Brownie", "Fondant au chocolat et aux noix.",
                    Categorie.DESSERT, EtatRecette.PUBLIC, 8, 15, 25,
                    List.of("200 g de chocolat", "150 g de beurre", "150 g de sucre", "3 œufs", "80 g de farine",
                            "Noix"),
                    List.of("Faire fondre chocolat et beurre.", "Ajouter sucre, œufs, farine et noix.",
                            "Cuire 25 minutes à 180 °C."),
                    List.of("Chocolat", "Goûter")),
            new Courte("Crumble aux pommes", "Pommes fondantes sous une pâte sablée croustillante.",
                    Categorie.DESSERT, EtatRecette.PUBLIC, 6, 15, 35,
                    List.of("6 pommes", "150 g de farine", "100 g de sucre", "100 g de beurre", "Cannelle"),
                    List.of("Couper les pommes en dés dans le plat.", "Sabler farine, sucre et beurre.",
                            "Couvrir les pommes et cuire 35 minutes."),
                    List.of("Fruits", "Four", "Classique")),
            new Courte("Panna cotta coulis de fruits rouges", "Crème italienne prise, coulis acidulé.",
                    Categorie.DESSERT, EtatRecette.PUBLIC, 6, 15, 5,
                    List.of("50 cl de crème", "60 g de sucre", "3 feuilles de gélatine", "250 g de fruits rouges"),
                    List.of("Chauffer la crème sucrée et y fondre la gélatine.", "Verser en verrines et laisser prendre.",
                            "Mixer les fruits en coulis et napper."),
                    List.of("Italie", "Fruits")),
            new Courte("Fondant au chocolat", "Cœur coulant, cuisson courte.",
                    Categorie.DESSERT, EtatRecette.PUBLIC, 6, 15, 12,
                    List.of("200 g de chocolat", "150 g de beurre", "4 œufs", "100 g de sucre", "50 g de farine"),
                    List.of("Faire fondre chocolat et beurre.", "Ajouter œufs, sucre et farine.",
                            "Cuire 12 minutes à 200 °C pour garder le cœur coulant."),
                    List.of("Chocolat", "Four")),
            new Courte("Eau aromatisée concombre menthe", "Eau fraîche parfumée, sans sucre.",
                    Categorie.BOISSON, EtatRecette.PUBLIC, 6, 5, 0,
                    List.of("1,5 L d'eau", "1/2 concombre", "Menthe", "1 citron vert"),
                    List.of("Trancher le concombre et le citron.", "Laisser infuser 2 h au frais avec la menthe."),
                    List.of("Été", "Léger")),
            new Courte("Limonade au gingembre", "Pétillante et piquante.",
                    Categorie.BOISSON, EtatRecette.PUBLIC, 6, 10, 5,
                    List.of("1 morceau de gingembre", "3 citrons", "80 g de sucre", "1 L d'eau gazeuse"),
                    List.of("Faire un sirop avec le gingembre râpé et le sucre.",
                            "Ajouter le jus de citron et l'eau gazeuse au moment de servir."),
                    List.of("Été", "Épicé")),
            new Courte("Patates douces rôties", "Quartiers rôtis au paprika fumé.",
                    Categorie.ACCOMPAGNEMENT, EtatRecette.PUBLIC, 4, 10, 35,
                    List.of("3 patates douces", "Paprika fumé", "Huile d'olive", "Sel"),
                    List.of("Couper en quartiers.", "Assaisonner et rôtir 35 minutes à 200 °C."),
                    List.of("Végétarien", "Four")),
            new Courte("Semoule aux herbes", "Semoule fine, citron et herbes, à finir de doser.",
                    Categorie.ACCOMPAGNEMENT, EtatRecette.PRIVE, 4, 10, 5,
                    List.of("250 g de semoule fine", "Persil", "Menthe", "1 citron", "Huile d'olive"),
                    List.of("Gonfler la semoule à l'eau bouillante.", "Ajouter les herbes, le citron et l'huile."),
                    List.of("Végétarien", "Rapide")));
}
