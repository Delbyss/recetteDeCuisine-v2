package cdad.projet.recettecuisine.init;

import cdad.projet.recettecuisine.api.dtos.personne.PersonneInscriptionDto;
import cdad.projet.recettecuisine.persistance.entities.Img;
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

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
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
 * Comptes (mot de passe commun : motdepasse) :
 * <ul>
 *   <li>lea@mijote.test : Léa, sans recette ni image ; donne des avis, commente, met en favori.</li>
 *   <li>malik@mijote.test : Malik, 3 recettes (1 publique, 2 privées).</li>
 *   <li>camille@mijote.test : Camille, 8 recettes publiques (de quoi tester la pagination, ex. ?size=4).</li>
 * </ul>
 * Images : src/main/resources/jeu-essai/ (licences dans LICENCES.md).
 */
@Component
@ConditionalOnBooleanProperty(name = "app.jeu-essai.enabled", matchIfMissing = true)
public class JeuEssai {
    private static final Logger LOG = LoggerFactory.getLogger(JeuEssai.class);
    private static final String MOT_DE_PASSE = "motdepasse";

    private final PersonneRepository personnesEnBase;
    private final InscriptionService inscriptions;
    private final PersonneService personnes;
    private final ImgService images;
    private final RecetteService recettes;
    private final AvisService avis;
    private final CommentaireService commentaires;
    private final FavoriService favoris;
    private final ConsultationService consultations;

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

        // ---------- Personnes ----------
        var lea = inscrire("Léa", "lea@mijote.test");
        var malik = inscrire("Malik", "malik@mijote.test");
        var camille = inscrire("Camille", "camille@mijote.test");
        Connexion.enTantQue(malik, () -> avatar(malik, "avatar-malik.png"));
        Connexion.enTantQue(camille, () -> avatar(camille, "avatar-camille.png"));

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

        LOG.info("Jeu d'essai créé : 3 personnes, {} recettes (voir init/JeuEssai pour les comptes).",
                recettesMalik.size() + recettesCamille.size());
    }

    private Personne inscrire(String pseudo, String adresseMail) {
        var dto = new PersonneInscriptionDto();
        dto.setPseudo(pseudo);
        dto.setAdresseMail(adresseMail);
        dto.setMotDePasse(MOT_DE_PASSE);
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
            return recette;
        };
        return recettes.createWith(assembler, contenu);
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
}
