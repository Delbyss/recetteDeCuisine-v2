Lire cet index avant de proposer une solution ; ouvrir la fiche pour ses raisons, alternatives et réserves.

## [Modèle JPA (MOD)](modele-jpa.md)

Vue d'ensemble des entités, bornes et longueurs : [modele-jpa-recap.md](modele-jpa-recap.md).

MOD-01 — Recette centrale et enfants propres à chaque recette — actif
MOD-02 — Catégorie enum et profil intégré à Personne — actif
MOD-03 — Associations explicites plutôt que ManyToMany — actif
MOD-04 — IDs techniques Long pour les entités simples — actif
MOD-05 — Ancien ID artificiel des associations — remplacé par MOD-06
MOD-06 — Deux FK comme clé primaire avec une clé partagée — actif
MOD-07 — Égalité par clé et hash stable par type — actif
MOD-08 — Exception dans hashCode pour une entité sans ID — abandonné
MOD-09 — isNew par version et contrôle des clés complètes — actif
MOD-10 — Une FK enfant et des index explicites — actif
MOD-11 — Contraintes de taille et bornes métier initiales — actif
MOD-12 — Portions à 1 dans l’assemblage seulement — à arbitrer
MOD-13 — Consultation regroupe historique et favori — remplacé par MOD-16
MOD-14 — Un avis par personne et recette — actif
MOD-15 — Dates techniques en Instant, produites par le serveur — actif
MOD-16 — Favori indépendant de Consultation — actif
MOD-17 — Commentaire distinct de l’avis — actif
MOD-18 — Pseudo unique et retrait du champ archive — actif

## [DTO et validation (DTO)](dto-validation.md)

DTO-01 — Entités comme source des règles de base — actif
DTO-02 — Champs DTO explicites pour l’IDE — actif
DTO-03 — Ancien contrat DTO unique — remplacé par DTO-04
DTO-04 — Lecture, écriture et modification distinctes par ressource — actif
DTO-05 — Parents métier CommunDto retirés — remplacé par DTO-06
DTO-06 — Contrats indépendants, bases techniques seulement — actif
DTO-07 — Ancien RuleInjection intégré dans utils — remplacé par DTO-08
DTO-08 — CopieAnnotationAttribue configurable, étape intermédiaire — remplacé par DTO-10
DTO-09 — Ancienne adaptation facultative des contraintes — remplacé par DTO-10
DTO-10 — CopieContraintes copie fidèlement les contraintes — actif
DTO-11 — CopieContraintes initialement limitée à value et Exclude — remplacé par DTO-12
DTO-12 — Sélection globale et locale inspirée de ToString — actif
DTO-13 — Priorité des annotations locales et exclusions explicites — actif
DTO-14 — Nullabilité des IDs de relation copiée explicitement — actif
DTO-15 — Include exige une source, Exclude sans source reste permis — actif
DTO-16 — Rapport de correspondance conservé dans les sources DTO — actif
DTO-17 — Rapports stables et conservation du texte inhabituel — actif
DTO-18 — Garde-fou de copie au démarrage — actif
DTO-19 — MapStruct avec listes blanches et instance chargée — actif
DTO-20 — Références en ID et lecture de proxy sans chargement — actif
DTO-21 — READ_ONLY JSON distinct de la documentation — actif
DTO-22 — Required indépendant de nullable, défaut GlobalSchema — actif
DTO-23 — Résolveur de nullabilité simple et récursif — actif
DTO-24 — Schémas par contrat, sans stratégie ALWAYS ni Partial global — actif
DTO-25 — Ancien second passage Bean Validation vers Swagger — remplacé par DTO-23
DTO-26 — Annotations composées à la place de la copie — abandonné
DTO-27 — Règles des listes dans l'entité, @Valid ajouté par le copieur — actif
DTO-28 — Include vers une autre classe, sur un élément, et règles de conteneur — actif
DTO-29 — Chaînes d'entrée décrites sans @NotBlank — actif

## [Contrats API (API)](api-contrats.md)

API-01 — Routes versionnées avec slash final — actif
API-02 — CRUD commun et PUT/PATCH distincts — actif
API-03 — Ancien PATCH ignorant les nulls — remplacé par API-04
API-04 — PATCH distingue absent et null en application/json — actif
API-05 — Validation des champs présents avant chargement — actif
API-06 — Pas de validation complète finale du PATCH — actif
API-07 — Identité d’association imposée par le chemin — actif
API-08 — Liste légère et détail complet de recette — actif
API-09 — Écriture groupée sans supprimer les routes enfants — remplacé par API-15
API-10 — Fusion des enfants selon ID — remplacé par API-15
API-11 — Ancienne fusion/ordre stable des enfants — remplacé par API-15
API-12 — Vues réelles et compteur agrégé non définis — remplacé par API-16
API-13 — Minimum publiable non imposé au-delà du contrat courant — à arbitrer
API-14 — Pagination commune et filtrage avant totaux — actif
API-15 — Collections imbriquées remplacées intégralement — actif
API-16 — Signal de vue après consultation et compteur daté — actif
API-17 — Tri dérivé du DTO retourné — actif
API-18 — Avis et commentaires ont des contrats distincts — actif
API-19 — Version client facultative contre les modifications périmées — actif
API-20 — Favoris séparés des consultations — actif
API-21 — Listes bornées et filtre par auteur — actif
API-22 — Normaliser les textes JSON avant validation — actif
API-23 — operationId stable pour le client généré — actif
API-24 — Formats de réponse OpenAPI explicites — actif

## [Services et repositories (SVC)](services-repositories.md)

SVC-01 — Interfaces et implémentations avec commons génériques — actif
SVC-02 — Transactions de service, lecture readOnly — actif
SVC-03 — Assemblage et mutation dans la transaction — actif
SVC-04 — Pas de Valid anticipé sur le CRUD en entités — actif
SVC-05 — Absence métier distincte d’une panne — actif
SVC-06 — Ancien ResourcePermissions — remplacé par SVC-12
SVC-07 — Ancien RecetteContenuUpdater — remplacé par API-15
SVC-08 — Construire le détail DTO dans la transaction — à arbitrer
SVC-09 — Ancien catalogue de tags — remplacé par SVC-13
SVC-10 — Purge des tags orphelins différée — remplacé par SVC-14
SVC-11 — Ancien mode de requête sans flush prématuré — remplacé par API-15
SVC-12 — Droits de lecture en repository, écriture en service — actif
SVC-13 — Tags normalisés et visibles selon les recettes — remplacé par SVC-14
SVC-14 — Purge de tag orphelin protégée contre la concurrence — actif
SVC-15 — Préserver les méthodes communes restaurées après revue — actif

## [Sécurité et authentification (SEC)](securite-auth.md)

SEC-01 — Ancien HTTP Basic et sécurité dev permissive — remplacé par SEC-03
SEC-02 — Ancienne session cookie et jeton CSRF — remplacé par SEC-03
SEC-03 — JWT et refresh alignés sur l’exemple retrouvé — actif
SEC-04 — Connexion par mail normalisé et BCrypt — actif
SEC-05 — Inscription distincte, sans mot de passe dans les sorties — actif
SEC-06 — JWT à identité stable, compte revérifié — actif
SEC-07 — Refresh opaque, hash en base et cookie HttpOnly — actif
SEC-08 — Rotation et révocation de famille commitée — actif
SEC-09 — Sept jours glissants sans maximum absolu ni purge — actif
SEC-10 — Logout révoque le refresh, pas le JWT déjà émis — actif
SEC-11 — Routes à cookie protégées par JSON et origine — actif
SEC-12 — Secret JWT obligatoire via environnement ou env local — actif
SEC-13 — Basic étranger ignoré, Bearer invalide refusé — actif
SEC-14 — Documentation publique GET, HEAD et YAML — actif
SEC-15 — Profils publics sans mail, contenus filtrés — actif
SEC-16 — Ancienne règle de confidentialité par lecteur — remplacé par SEC-27
SEC-17 — Auteur de recette imposé par le JWT — actif
SEC-18 — Ancienne visibilité booléenne des recettes — remplacé par SEC-19
SEC-19 — EtatRecette obligatoire, sans défaut backend — actif
SEC-20 — Recette masquée comme introuvable — actif
SEC-21 — Swagger manuel pour le JWT, cookie refresh automatique — actif
SEC-22 — Suppression de compte complète hors périmètre TP — différé
SEC-23 — Retrait d’activité après masquage partiellement permis — à arbitrer
SEC-24 — Anti-abus et opérations sensibles non arbitrés — à arbitrer
SEC-25 — Refresh sérialisé par verrou SQL personne — actif
SEC-26 — DELETE compte retiré du périmètre du TP — actif
SEC-27 — Activités visibles selon recette et auteur — actif

## [Images (IMG)](images.md)

IMG-01 — Ancienne image publique par personne 0 — remplacé par IMG-03
IMG-02 — Ancien enum de visibilité PERSONNELLE/PUBLIQUE — remplacé par IMG-03
IMG-03 — Rôle STANDARD ou PERSONNELLE distinct de l’accès — actif
IMG-04 — publicAccessible et Formula visibilité — remplacé par IMG-25
IMG-05 — Lecture et réutilisation d’image sont des droits différents — actif
IMG-06 — Image STANDARD réelle par défaut à l’inscription — remplacé par IMG-21
IMG-07 — Upload et stockage local pour le TP — actif
IMG-08 — JPEG et PNG réels, SVG et GIF refusés — actif
IMG-09 — Anonymisation dédiée annulée — abandonné
IMG-10 — Limites réelles centralisées sur les fichiers — actif
IMG-11 — Stockage privé et clés serveur ; cache privé une heure — actif
IMG-12 — Ancien isReferenced distinct de publicAccessible — remplacé par IMG-25
IMG-13 — Suppression propriétaire seulement et FK connues en 409 — actif
IMG-14 — Compensation disque et nettoyage après commit — actif
IMG-15 — tailleOctets retirée de la persistance et des DTO — actif
IMG-16 — Bibliothèque générique et table ImageAccess — remplacé par IMG-23
IMG-17 — Purge d’images, trigger et tâche planifiée différés — différé
IMG-18 — Immuabilité globale des fichiers image — remplacé par IMG-24
IMG-19 — Ancienne archive de Img — remplacé par IMG-26
IMG-20 — Largeur et hauteur retirées de Img (le front lit l’image) — actif
IMG-21 — Image facultative pour Personne et Recette — actif
IMG-22 — Cache privé des images une heure — actif
IMG-23 — Galerie et réutilisation des images personnelles — actif
IMG-24 — Pas de route de remplacement de fichier — actif
IMG-25 — Visibilité et utilisation de l’image distinctes — actif
IMG-26 — Date de création conservée, archive retirée — actif

## [Publication et concurrence (PUB)](publication-concurrence.md)

PUB-01 — Anciennes dates de création et modification de recette — remplacé par PUB-04
PUB-02 — Avertissement par révision et historique complet — abandonné
PUB-03 — Date de dernière republication abandonnée — remplacé par PUB-04
PUB-04 — Une date de première publication, serveur et immuable — actif
PUB-05 — Contenu figé après première publication — remplacé par PUB-13
PUB-06 — Nouvelle recette pour une variante, copie côté client — actif
PUB-07 — DELETE physique avant publication, archivage ensuite — remplacé par PUB-13
PUB-08 — Photo publiée protégée aussi sur l’API image — remplacé par IMG-24
PUB-09 — Gel après publication — remplacé par PUB-13
PUB-10 — Précondition client contre les anciens formulaires — remplacé par API-19
PUB-11 — Verrou pessimiste parent commun aux écritures — à arbitrer
PUB-12 — Version technique distincte d’une révision métier — actif
PUB-13 — Contenu figé au premier avis — actif
PUB-14 — Version du parent après remplacement de collections — actif

## [Erreurs (ERR)](erreurs.md)

ERR-01 — ProblemDetail commun pour MVC et Security — actif
ERR-02 — Ancienne hiérarchie d’exceptions métier — remplacé par ERR-11
ERR-03 — Erreurs de saisie adaptées au type d’entrée — actif
ERR-04 — Erreurs de champ sans valeurs rejetées ni traces — actif
ERR-05 — Statuts et en-têtes MVC préservés — actif
ERR-06 — Référence invalide distincte d’une panne de mapping — actif
ERR-07 — Conflits connus 409, concurrence V2 à vérifier — actif
ERR-08 — POST associations strict, sans upsert — actif
ERR-09 — Contraintes SQL nommées seulement, pas d’analyse du message — actif
ERR-10 — Messages d’authentification génériques — actif
ERR-11 — Gestionnaire réécrit, causes reconnues — actif
ERR-12 — Fonctionnalité non disponible — actif

## [Outillage et conventions (OUT)](outillage.md)

OUT-01 — Socle Java 25, Spring Boot et PostgreSQL — actif
OUT-02 — Ancienne base Docker sans persistance — remplacé par OUT-03
OUT-03 — Volume Docker, schéma jetable géré par Hibernate — actif
OUT-04 — Catalogue de commons, pas application de démonstration — actif
OUT-05 — Ancienne demande de deux constructeurs — remplacé par OUT-06
OUT-06 — Entités avec NoArgsConstructor et setters seulement — actif
OUT-07 — Messages explicites sur toutes les contraintes — actif
OUT-08 — Constantes privées au-dessus du champ — actif
OUT-09 — Retrait des Check manuels et longueur enum superflue — actif
OUT-10 — Getter/Setter de classe acceptés sans préférence absolue — actif
OUT-11 — ToString sans relations ni listes, mail exclu — actif
OUT-12 — Pipeline javac/MapStruct puis ASM avant tests et JAR — actif
OUT-13 — Maven Wrapper partagé et lancement depuis tout IDE — actif
OUT-14 — DevTools déclenché après transformation finale — actif
OUT-15 — Javadoc et bilans de traitement visibles — actif
OUT-16 — Tests uniquement sur demande ou accord ciblé — remplacé par OUT-26
OUT-17 — Audit point par point et accord avant correction — actif
OUT-18 — Réponses brèves, vérifiées et profondeur adaptée — actif
OUT-19 — Architecture flexible sans refonte standard imposée — actif
OUT-20 — Git à la racine, main et dépôt GitHub privé — actif
OUT-21 — Préserver fichiers et changements d’autres travaux — actif
OUT-22 — Distinguer vérification H2 et PostgreSQL réel — actif
OUT-23 — Copieur renommé copiecontraintes, doc courte + Javadoc — actif
OUT-24 — Copieur aligné sur Bean Validation : propriété = attribut + getters — actif
OUT-25 — Rangement cohérent des couches par domaine — actif
OUT-26 — Tests ciblés quand utiles, jamais systématiques — actif
OUT-27 — Scénario HTTP pour vérifier les contrats V2 — actif
OUT-28 — Threads virtuels activés pour le backend — actif
OUT-29 — Proxy de développement prévu pour le front — actif
OUT-30 — Jeu d'essai conditionnel créé par les services — actif
OUT-31 — Mettre springdoc à jour pour OpenAPI 3.1 — actif

## [Front Nuxt (FRONT)](frontend.md)

FRONT-01 — Nuxt 4 avec template UI et Tailwind — actif
FRONT-02 — npm sans gestionnaire global, dépôt Git à la racine — actif
FRONT-03 — Palette Mijote cohérente en clair et sombre — actif
FRONT-04 — Logo en composant Vue inline, SVG conservé — actif
FRONT-05 — Menu propre au projet dans la racine de l'application — actif

## À ne pas reproposer

MOD-02 — Ajouter une représentation minuscule de Categorie exigeant du code dédié.
MOD-02 — Transformer Categorie en entité avec image / rôle d'image SYS_CATEGORIE.
MOD-03 — Remplacer les entités d’association explicites par un ManyToMany direct.
MOD-04 — Renommer la base en AbstractClassicEntity.
MOD-05 — Rétablir un ID artificiel en plus des deux FK des associations.
MOD-06 — Remplacer sans nouveau besoin la clé partagée par des clés dédiées ou IdClass.
MOD-08 — Faire échouer hashCode quand une entité n’a pas encore d’ID.
MOD-15 — Créer un DTO d’entrée date/heure/fuseau pour les dates techniques de ce projet.
MOD-13 — Garder le favori sur Consultation : remplacé par un Favori séparé.
DTO-02 — Générer les champs DTO ou un parent Definition invisible dans les sources IDE.
DTO-03 — Revenir au DTO unique pour tous les contrats.
DTO-05 — Réintroduire des parents métier CommunDto et des getters redéfinis pour les obligations.
DTO-07 — Rétablir l’ancien RuleInjection à côté du copieur actuel.
DTO-08 — Rétablir la sélection générale d’annotations et les adaptations de CopieAnnotationAttribue.
DTO-09 — Affaiblir NotNull/NotBlank pour rendre un champ PATCH omissible.
DTO-11 — Revenir à une API du copieur limitée à value et Exclude paramétrable.
DTO-12 — Utiliser Include(exclude), un sauf ambigu ou Reference qui choisit aussi les contraintes.
DTO-14 — Recopier manuellement NotNull sur chaque ID de relation au lieu de sa source explicite.
DTO-24 — Fabriquer globalement des schémas Partial et imposer la stratégie ALWAYS.
DTO-25 — Réinjecter Validator et refaire un second parcours Swagger/Jackson pour la nullabilité.
DTO-26 — Remplacer la copie par des annotations composées (déjà essayé dans une version perdue : « bazar »).
API-03 — Ignorer un null explicite en PATCH au lieu de l’appliquer ou de le refuser.
API-05 — Charger systématiquement la ressource avant de valider les valeurs PATCH fournies.
API-06 — Ajouter une revalidation générale systématique après fusion du PATCH.
API-08 — Remplacer le détail intégré par des liens seuls ou ajouter des routes imbriquées sans besoin.
SVC-09 — Renommer ou supprimer globalement les tags partagés via le CRUD utilisateur.
SVC-10 — Purger naïvement sans gérer créations/liens concurrents ; la purge protégée est autorisée (SVC-14).
SEC-01 — Rétablir HTTP Basic, le compte temporaire ou un dev qui contourne les protections actuelles.
SEC-02 — Revenir à JSESSIONID et auth/csrf pour remplacer le JWT/refresh validé.
SEC-03 — Limiter la référence aux anciens exemples JWT simples sans refresh.
SEC-07 — Dupliquer le refresh HttpOnly dans un corps JSON lisible par JavaScript.
SEC-15 — Rendre publics tous les GET, y compris mails, historiques et favoris.
SEC-18 — Rétablir publique/archive comme booléens séparés pour les recettes.
SEC-19 — Choisir PRIVE par défaut dans le backend plutôt que laisser le front choisir.
IMG-01 — Créer un compte technique Personne 0 pour les images publiques.
IMG-02 — Confondre rôle STANDARD/PERSONNELLE et visibilité publique/privée.
IMG-08 — Accepter SVG ou GIF, même renommés avec une extension autorisée.
IMG-09 — Ajouter une anonymisation dédiée des images dans ce TP.
IMG-12 — Utiliser publicAccessible comme preuve qu’une image est référencée ou supprimable.
IMG-15 — Persister tailleOctets pour effectuer les contrôles de taille.

IMG-17 — Ajouter maintenant une purge, un trigger ou une tâche planifiée de nettoyage des images.

PUB-01 — Rétablir dateCreation/dateModification comme dates de recette.
PUB-02 — Créer révisions de favoris, avertissements de modification ou historique complet sans nouveau besoin.
PUB-03 — Actualiser datePublication à chaque restauration ou republication.
PUB-05 — Revenir au gel déclenché par première publication.
PUB-06 — Ajouter une copie de recette gérée automatiquement par le backend.
PUB-07 — Archiver les recettes déjà publiées ou conditionner la suppression à une vue tierce.
ERR-02 — Remplacer toute exception métier par les seules exceptions Spring Security.
ERR-08 — Transformer le POST d’avis en upsert, écrasement ou retry automatique ; le POST de vue reste l’exception explicitement prévue.
OUT-02 — Revenir à une base PostgreSQL sans volume de persistance.
OUT-04 — Transformer le catalogue java-socle en application Maven de démonstration.
OUT-05 — Imposer deux constructeurs d’entité après la correction vers NoArgsConstructor seul.
OUT-06 — Ajouter RequiredArgsConstructor ou un constructeur métier aux entités.
OUT-09 — Remplacer les Check retirés par des CheckConstraint manuels sans nouvelle demande.
OUT-16 — Exécuter automatiquement les tests en s’appuyant sur un ancien accord ponctuel.
OUT-17 — Appliquer toutes les recommandations des audits sans arbitrage utilisateur.
OUT-18 — Redemander mécaniquement un niveau pour une direction déjà précisément autorisée.
FRONT-02 — Installer pnpm globalement pour suivre le gestionnaire choisi par le template.
FRONT-03 — Forcer le mode clair et supprimer la prise en charge du mode sombre.
FRONT-04 — Réintroduire `v-html` pour afficher le logo.
