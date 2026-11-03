# Audit API, sécurité et métier — 21 octobre 2026

> **Lecture rapide :** commencer par le tableau ci-dessous et les décisions métier.
> **Verdict :** les contrôles de propriété et de visibilité sont bien présents.
> Les priorités restantes sont la protection contre les écritures périmées,
> quelques incohérences de validation/suppression et les limites anti-abus.
> Aucun contournement permettant de lire ou modifier arbitrairement les recettes
> d'un autre compte n'a été identifié dans les chemins examinés. Ce n'est pas une
> garantie d'absence de vulnérabilité.

## 1. Synthèse en une minute

**P1** = à traiter en priorité pour un usage multi-utilisateur/exposé ;
**P2** = bug ou règle importante à stabiliser ; **P3** = amélioration secondaire.
Ces priorités ne sont pas des scores CVSS. « Établi » signifie constaté dans le
code ; les scénarios décrits n'ont pas été reproduits à l'exécution.

| Réf. | Priorité | Nature / certitude | Constat | Action conseillée |
|---|---|---|---|---|
| [F01](#f01--un-ancien-formulaire-peut-effacer-des-modifications-récentes) | P1 | Défaut de conception établi | Une ancienne liste d'ingrédients peut effacer un ajout plus récent | Version d'agrégat exigée à l'écriture |
| [F02](#f02--les-limites-anti-abus-sont-incomplètes) | P1 si exposé | Protections absentes côté application ; exploitabilité non mesurée | Connexions, inscriptions, tableaux et stockage peuvent être sollicités en boucle | Limites de débit, taille, nombre et quotas |
| [F03](#f03--certaines-références-null-passent-le-patch) | P2 | Défaut de validation établi | `imgId:null` / `recetteId:null` passent la validation d'entrée | `@NotNull` sur ces propriétés PATCH, sans les rendre obligatoires si absentes |
| [F04](#f04--une-image-utilisée-nest-pas-forcément-publique) | P2 | Mauvaise condition établie ; statut SQL à vérifier | Supprimer une image utilisée uniquement par une recette privée n'est pas intercepté correctement | Vérifier toutes les références, pas `publicAccessible` |
| [F05](#f05--les-suppressions-nont-pas-de-politique-complète) | P2 | Liens bloquants établis ; réponse exacte dépend de JPA/BDD | Recette commentée/consultée/taguée et compte avec contenus peuvent être impossibles à supprimer | Définir nettoyage, conservation ou 409 explicite |
| [F06](#f06--des-conflits-prévisibles-restent-des-erreurs-500) | P2 | Couverture du handler établie | Doublons d'avis/favoris/liens, ordre d'étape occupé, verrou optimiste | Traduire les conflits connus en 409 |
| [F07](#f07--aucun-parcours-api-nenregistre-une-vraie-consultation) | P2 | Fonctionnalité absente établie | La dernière vue n'est jamais renseignée par une route | Définir et relier l'événement de consultation |
| [F08](#f08--le-retrait-dun-favori-peut-être-bloqué-par-la-visibilité) | P2 | Comportement établi ; règle métier à arbitrer | Une recette passée privée empêche le PATCH de son ancien favori | Autoriser le retrait de son activité sans redonner accès à la recette |
| [F09](#f09--les-401-nannoncent-pas-le-schéma-bearer) | P2 | Écart HTTP établi | Les 401 personnalisés n'ont pas de `WWW-Authenticate` | Challenge Bearer, jamais Basic |

**Ordre proposé :** F03 → F04/F05/F06 → F01 → F07/F08 → F09.
F02 passe devant si l'application est ouverte à des utilisateurs non maîtrisés.

## 2. Périmètre et limites de cette revue

- Sources de travail lues : contrôleurs, DTO/mappers, services, permissions,
  JWT/refresh, repositories, modèles liés, stockage/réencodage des images,
  gestion d'erreurs et configuration pertinente.
- Base Git : `de68762`, **avec les modifications locales non commitées**. Ce
  rapport ne décrit donc pas seulement ce commit ; les numéros de lignes peuvent
  évoluer après une correction.
- **Aucun test, compilation, serveur ou accès à la base lancé pour cet audit.**
  Inspection statique et lecture de métadonnées de quelques `.class` déjà présents
  avec `javap`, sans exécuter l'application. Ces binaires ne remplacent pas une
  validation du déploiement réel.
- Pas de pentest, de mesure de charge, d'audit des dépendances/CVE, de vérification
  du proxy/TLS/pare-feu ni de scénario concurrent exécuté.
- Le choix `create-drop` est volontaire dans ce TP sans données utiles : **il
  n'est pas compté comme anomalie ici**. Le rapport du 20 octobre est conservé,
  mais plusieurs de ses constats de sécurité sont désormais dépassés.
- Seul ce nouveau rapport est ajouté au code documentaire ; aucune correction
  applicative n'est faite pendant l'audit.

## 3. Constats et recommandations

### F01 — Un ancien formulaire peut effacer des modifications récentes

**P1 · intégrité des données · conception établie, scénario non exécuté.**

**Exemple :** deux onglets chargent les ingrédients 12 et 13. Le premier ajoute
le 14. Le second envoie ensuite son ancien tableau `[12,13]` avec un texte corrigé.
Le service recharge la collection actuelle, puis supprime le 14 parce qu'il est
absent du tableau reçu. Aucune précondition client n'indique que le formulaire
était fondé sur une ancienne version.

`@Version` existe en JPA, mais la version reçue dans les DTO est en lecture seule.
Cela peut détecter certaines transactions qui se chevauchent ; **cela ne détecte
pas un formulaire périmé envoyé après le commit de la première transaction**.
Les routes individuelles de modification des enfants compliquent également la
notion de version globale de la recette.

**Recommandation :** utiliser une révision de recette représentant tout l'agrégat,
exigée pour les remplacements : par exemple `ETag` + `If-Match`, avec 412 si la
précondition échoue. Faire évoluer cette révision aussi lors d'une modification
individuelle d'ingrédient/étape/ustensile. Un verrou serveur seul ne suffit pas
contre l'ancien formulaire. Pour une concurrence réelle entre routes groupées
et individuelles, définir aussi une stratégie commune de coordination.

**Sources :** [suppression des éléments absents](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/service/RecetteContenuUpdater.java#L41-L74),
[version JSON en lecture seule](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/dtos/commons/DtoVersionnage.java#L8-L14),
[rechargement puis mutation](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/service/commons/AbstractService.java#L50-L61).

### F02 — Les limites anti-abus sont incomplètes

**P1 avant exposition · risque de disponibilité, pas une attaque démontrée.**

Les bornes par image sont réelles et utiles : 5 Mio, dimensions/pixels contrôlés.
En revanche, je n'ai trouvé dans le code applicatif ni limitation de débit sur
login/inscription/upload, ni quota d'images par compte, ni maximum d'ingrédients
ou d'ustensiles par recette. La configuration borne le multipart, pas explicitement
les corps JSON de recette. Les tableaux sont ensuite validés, parcourus et écrits
dans la même transaction.

**Conséquences possibles :** essais de mots de passe en boucle, coût BCrypt,
décodages simultanés, remplissage du disque/de la base et réponses de détail très
volumineuses. Deux buffers de pixels de 12 millions de pixels peuvent déjà
représenter environ **96 Mo** à 4 octets/pixel, hors autres allocations : c'est
un ordre de grandeur, pas une mesure de consommation effective. La limite du
fichier réencodé est vérifiée après encodage en mémoire.

**Recommandation :** petits plafonds métier sur les tableaux, taille maximale des
requêtes JSON, quota disque/compte et limitation de débit/concurrence sur les
routes coûteuses. Vérifier les limites d'un éventuel proxy avant de conclure à
une absence de protection dans l'installation entière. Ne pas prétendre que la
pagination est illimitée : Spring peut déjà appliquer son propre plafond.

**Sources :** [configuration](../back/recetteCuisine/src/main/resources/application.yaml#L31-L48),
[tableaux d'entrée](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/dtos/recette/RecetteEcritureDto.java#L44-L61),
[décodage/réencodage](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/service/image/ImageSanitizer.java#L35-L99),
[connexion](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/controllers/AuthController.java#L55-L63).

### F03 — Certaines références `null` passent le PATCH

**P2 · bug de validation établi.**

> **Mise à jour du 22/10/2026 : correction implémentée.** Les IDs des relations des DTO
> sont reliés à leur champ source via `CopieConstraint.Include(sourceField = "…", only = {NotNull.class})`.
> La nullabilité vient désormais de l'entité ; l'image facultative d'inscription reste une exception explicite.
> Validation du 22/10/2026 : suite complète `mvn test` réussie, 228 tests sans échec ni erreur.
> Les cinq références PATCH sont vérifiées par MVC ; copie et rapports ont leurs tests dédiés.
> Pas de validation PostgreSQL réel ni de navigateur.
> Le constat ci-dessous décrit l'état audité avant correction.

| Entrée | Ce qui manque | Effet déduit |
|---|---|---|
| PATCH ingrédient/étape/ustensile avec `{"recetteId":null}` | `@NotNull` sur l'ID de recette | Référence mise à null, puis déréférencement dans le contrôle de propriété : chemin vers une 500 |
| PATCH recette/personne avec `{"imgId":null}` | `@NotNull` sur l'ID image | Validation d'entrée acceptée, erreur repoussée à JPA/BDD ; 400 tardive ou 500 selon l'enrobage |

`@Positive` n'interdit pas `null`. Le copieur ne peut pas déduire automatiquement
les contraintes d'une relation `img` vers un champ différent `imgId`. La lecture
des binaires existants confirme l'absence de `@NotNull` sur les deux exemples
`RecetteModificationDto.imgId` et `IngredientModificationDto.recetteId`.

**Recommandation :** ajouter explicitement `@NotNull` sur les références
obligatoires des DTO PATCH. Avec `PatchSupport`, **absent reste autorisé** ; seul
le `null` effectivement fourni est refusé avant chargement. Pas besoin de
revalider tout l'état final ni de rendre tous les champs obligatoires en PATCH.

**Sources :** [recette DTO](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/dtos/recette/RecetteModificationDto.java#L40-L43),
[ingrédient DTO](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/dtos/ingredient/IngredientModificationDto.java#L18-L21),
[mapper de relation](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/dtos/mapper/IngredientMapper.java#L29-L42),
[déréférencement de la recette](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/security/ResourcePermissions.java#L40-L49),
[filtrage PATCH par présence](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/controllers/commons/PatchSupport.java#L39-L56).

### F04 — Une image utilisée n'est pas forcément publique

**P2 · condition erronée établie ; résultat SQL non reproduit.**

> **Mise à jour du 22/10/2026 : correction implémentée.** La suppression utilise désormais
> `ImgRepository.isReferenced(id)` (deux `EXISTS`, sans colonne ni filtre de visibilité),
> et non `publicAccessible`. Les FK connues sont traduites en 409 au flush de cette suppression,
> avant de programmer le nettoyage du fichier après commit. `isPublicAccessible()` reste dédié à la lecture.
> Règle précisée par l'utilisateur : image privée masquée en 404 aux non-propriétaires,
> image publique lisible mais mutations d'autrui en 403 ; écritures anonymes toujours en 401.
> Validation du 22/10/2026 : suite complète `mvn test` réussie, 228 tests sans échec ni erreur.
> Les parcours images/permissions et références privées/archivées sont exercés en MVC avec H2 et fichiers temporaires.
> Les violations de FK concurrentes sont simulées dans les tests unitaires, pas reproduites en concurrence réelle.
> PostgreSQL réel et navigateur non validés.
> Le constat ci-dessous décrit l'état audité avant correction ; la ligne d'accès aux images privées de la matrice §7 est actualisée.

`ImgServiceImpl.deleteById` utilise `isPublicAccessible()` pour décider si l'image
est utilisée. Depuis les états de recette, une image peut être **privée ET
référencée par une recette PRIVE/ARCHIVE**. Elle passe alors le contrôle, mais la
clé étrangère `recettes.img_id` doit empêcher sa suppression ; le handler actuel
ne traduit pas cette contrainte en conflit métier connu.

**Conséquence attendue :** erreur technique, généralement 500, au lieu du 409
annoncé. La contrainte et le nettoyage après commit protègent normalement la
base et le fichier : ce constat n'est pas une preuve de suppression du fichier.

**Recommandation :** requête `exists` sur **toutes** les références Personne et
Recette, quel que soit l'état. Garder les FK et gérer aussi une référence ajoutée
concurremment. Ne pas réutiliser un booléen de visibilité pour le cycle de vie.

**Sources :** [suppression image](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/service/impl/ImgServiceImpl.java#L70-L77),
[formule publique](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/models/Img.java#L38-L45),
[FK obligatoire](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/models/Recette.java#L106-L109).

### F05 — Les suppressions n'ont pas de politique complète

**P2 · relations bloquantes établies ; manifestation exacte à vérifier sur BDD.**

> **Mise à jour du 23/10/2026, partie recettes implémentée.** La règle choisie est :
> jamais publiée (`datePublication` nulle) → suppression physique avec ses enfants et liens
> tags/avis/consultations ; déjà publiée → archivage, en conservant contenu, activités et liens.
> Comptes, tags globaux et images ne sont pas supprimés en cascade. Le contenu, image comprise,
> est figé après première publication ; cette date serveur ne change pas lors d'un retrait/restauration.
> Les routes individuelles de contenu et le remplacement de sa photo ne contournent pas ce gel.
> TODO : une recette archivée conserve sa référence image et en bloque toujours la suppression.
> Validation : `mvn test` réussit avec **237 tests, aucun échec, aucune erreur**. Les neuf tests
> `RecettePublicationApiTest` couvrent aussi les écritures individuelles, les suppressions/archivages
> et deux scénarios concurrents avec H2 (édition en cours et parent déjà chargé devenu périmé).
> PostgreSQL réel et navigateur non validés ; aucun pourcentage de couverture exhaustive mesuré.
> La politique de suppression des comptes reste à arbitrer ; F05 n'est donc pas intégralement clos.
> Les paragraphes ci-dessous décrivent l'état audité avant cette décision.

- Une recette supprime ses ingrédients/étapes/ustensiles en cascade, **pas** ses
  avis, consultations et liens de tags. Une seule consultation d'un autre compte
  peut donc suffire à bloquer son DELETE. Son auteur ne peut pas supprimer cette
  consultation privée d'autrui pour débloquer l'opération.
- Un compte possédant recettes/images/avis/consultations rencontre des FK sans
  nettoyage métier prévu. Les refresh tokens ont, eux, un `ON DELETE CASCADE` :
  **ce ne sont pas ces jetons qui bloquent à eux seuls la suppression du compte**.

**Recommandation :** choisir explicitement : archivage, suppression avec nettoyage
interne autorisé, ou refus 409 expliquant les dépendances. Un nettoyage interne
de consultations lors de la suppression d'une recette ne doit pas donner au
propriétaire un droit général de consulter l'historique de ses lecteurs.
Ne pas ajouter aveuglément une cascade vers les comptes, images ou tags partagés.

**Sources :** [collections Recette](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/models/Recette.java#L128-L147),
[collections Personne](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/models/Personne.java#L59-L69),
[DELETE générique](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/service/commons/AbstractService.java#L94-L100),
[cascade des refresh](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/models/RefreshToken.java#L31-L35).

### F06 — Des conflits prévisibles restent des erreurs 500

**P2 · traitement manquant établi ; détail des exceptions dépend du moteur.**

> **Mise à jour du 23/10/2026 : correction implémentée.** Les POST d'avis, consultations et
> liens de tags vérifient le doublon après contrôle des droits, sous le verrou du parent,
> puis refusent en 409 sans modifier l'existant. L'ordre d'étape occupé est vérifié avant flush,
> en excluant l'étape elle-même. `KnownConflict` centralise les messages et les contraintes
> SQL explicitement reconnues, y compris les PK PostgreSQL des associations.
> Les conflits de version/verrou Spring/JPA/Hibernate, directs ou enveloppés au commit,
> donnent 409 ; les erreurs SQL inconnues restent 500. Pas d'upsert ni de retry automatique.
> Validation : **252 tests réussis**, dont trois doubles POST concurrents réels en MVC/H2
> (avis, consultations, liens de tags), refus des ordres occupés en POST/PATCH/PUT/déplacement,
> et tests du handler pour les versions/verrous enveloppés et les contraintes inconnues.
> Les noms de PK PostgreSQL attendus sont testés par simulation ; pas de PostgreSQL réel exécuté.
> Les paragraphes ci-dessous décrivent l'état audité avant correction.

Exemples : deuxième POST du même avis/personne-recette, du même favori ou lien de
tag ; étape créée via sa route individuelle sur un ordre déjà occupé ; conflit
optimiste entre deux écritures simultanées. Le handler ne reconnaît que les
unicités mail et nom de tag. Les autres conflits retombent vers la 500 générique.

Les associations à clé composée considèrent une version nulle comme une création :
un second POST n'est donc pas un « mettre à jour si déjà présent » prévu par le
service. Un double clic peut être perçu comme une panne serveur.

**Recommandation :** traiter les contraintes métier identifiées et les exceptions
de verrouillage en 409. Pour les favoris, choisir un contrat de création stricte
ou d'upsert/idempotence. Garder les véritables erreurs SQL inconnues en 500,
sans publier les noms de tables/contraintes ni leurs valeurs.

**Sources :** [handler intégrité et repli](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/controllers/handlers/GlobalExceptionHandler.java#L68-L84),
[handler générique](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/controllers/handlers/GlobalExceptionHandler.java#L157-L164),
[identification d'une création composée](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/models/commons/BaseCompositePersistable.java#L32-L35),
[ordre unique des étapes](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/models/Etape.java#L15-L29).

### F07 — Aucun parcours API n'enregistre une vraie consultation

**P2 · fonctionnalité absente du code routé examiné.**

`Consultation.enregistrerVue()` existe, mais aucun appel n'a été trouvé dans le
code applicatif. Le mapper ne copie que `favori` en écriture ; le DTO ne permet
pas d'envoyer la date. Lire une recette ne déclenche pas non plus d'enregistrement.

**Conséquence :** les lignes créées via l'API peuvent servir aux favoris, mais
`dateDerniereVue` reste nulle ; l'historique de vraies lectures n'est pas alimenté.
Cela ne signifie pas qu'il faut permettre au client d'inventer la date.

**Recommandation :** définir un événement explicite de consultation, daté côté
serveur, distinct du simple changement de favori. Ne pas incrémenter arbitrairement
des vues lors de toute prélecture du front. Le compteur public agrégé reste un
chantier différent, déjà identifié auparavant.

**Sources :** [méthode non raccordée](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/models/associations/Consultation.java#L41-L53),
[champs réellement écrits](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/dtos/mapper/ConsultationMapper.java#L43-L47),
[routes actuelles](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/controllers/ConsultationController.java#L28-L50).

### F08 — Le retrait d'un favori peut être bloqué par la visibilité

**P2 · comportement établi, correction à décider selon la règle métier.**

Un compte met une recette publique en favori. Son auteur la rend privée. Le compte
conserve l'accès à **sa propre consultation**, mais le PATCH `{"favori":false}`
est refusé par le contrôle final de visibilité de la recette. DELETE de cette
même consultation reste autorisé.

Un cas proche concerne les avis : l'ancien auteur de l'avis ne peut plus le lire
ou le modifier si la recette est cachée, mais il peut le supprimer. Ce n'est pas
un contournement de confidentialité ; c'est une politique de gestion personnelle
actuellement asymétrique.

**Recommandation :** autoriser au minimum le retrait de son favori/suppression
de son activité sans exiger que la recette soit encore consultable ; continuer
de refuser la création d'un nouveau lien ou d'une nouvelle vue vers une recette
invisible. Décider séparément du droit à revoir/modifier son ancien avis.

**Sources :** [lecture et écriture d'une consultation](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/security/ResourcePermissions.java#L48-L77),
[contrôle final des références](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/service/commons/AbstractService.java#L53-L60),
[DELETE et contrôle de propriétaire](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/service/impl/ConsultationServiceImpl.java#L31-L56).

### F09 — Les 401 n'annoncent pas le schéma Bearer

**P2 · écart de conformité HTTP établi, pas une faille d'autorisation.**

Les réponses 401 construites dans les filtres et le handler MVC n'ajoutent pas de
`WWW-Authenticate`. Or HTTP exige au moins un challenge applicable pour une 401.
Éviter de réactiver HTTP Basic est correct ; supprimer aussi le challenge Bearer
n'est pas nécessaire.

**Recommandation :** pour les ressources protégées par JWT, renvoyer par exemple
`WWW-Authenticate: Bearer realm="recette-cuisine"`, et garder le corps d'erreur
générique. Ne pas réintroduire `Basic`. Adapter le contrat de tests correspondant
lorsqu'une validation sera autorisée.

**Sources :** [erreurs filtre](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/security/SecurityErrorHandlers.java#L26-L29),
[erreurs MVC](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/controllers/handlers/GlobalExceptionHandler.java#L56-L59),
[en-têtes communs](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/controllers/handlers/ApiProblemResponses.java#L22-L32),
[RFC 9110 §15.5.2](https://www.rfc-editor.org/rfc/rfc9110#section-15.5.2),
[RFC 6750 §3](https://www.rfc-editor.org/rfc/rfc6750#section-3).

## 4. Règles métier à décider — pas des vulnérabilités automatiquement

| Sujet | Ce que le code permet aujourd'hui | Décision recommandée / question métier |
|---|---|---|
| Publication | `PUBLIC` avec tableaux vides ; image référencée pouvant n'avoir aucun fichier | Définir le minimum publiable, si souhaité ; garder un brouillon incomplet possible |
| Archivage de recette | Décision du 23/10 : contenu figé après première publication, même en PRIVE/ARCHIVE ; l'auteur peut changer l'état, pas le contenu | Implémenté pour les recettes ; aucune copie automatisée par le backend |
| Avis sur sa propre recette | Autorisé : aucune interdiction d'auto-évaluation | Autoriser explicitement ou interdire côté service, pas seulement côté front |
| Confidentialité des tags | Catalogue global public, même si un tag a été créé pour une recette privée ; le lien de recette reste filtré | Ne pas considérer le nom d'un tag global comme une information privée |
| Compte archivé | Connexion/JWT refusés ; profil et ses images de profil peuvent rester publics | Décider si désactivation de connexion signifie aussi retrait public du profil/contenu |
| Changement de mail | Autorisé avec le Bearer courant, sans vérification du nouveau mail ni mot de passe redemandé | Acceptable pour TP ; renforcer les opérations sensibles si usage réel |
| Existence d'un compte | Inscription renvoie 409 « adresse mail déjà utilisée » | Permet de tester l'existence d'une adresse connue ; décider si ce signal est acceptable |
| Gestion du compte | Pas de route de changement/réinitialisation de mot de passe ni de parcours d'archivage utilisateur identifié | Définir ces fonctions avant d'en dépendre côté front ; ne pas les annoncer comme disponibles |
| Contenu « complet » | Ingrédients/étapes/ustensiles intégrés ; pas les tags/avis | Ajouter une projection de tags ou un filtre de liens si le front en a besoin, pas forcément les avis complets |
| Date/révision de recette | Décision du 23/10 : seule datePublication de première publication ; contenu ensuite figé, pas de date de modification | Les écritures de contenu et la publication partagent un verrou du parent ; les anciens formulaires de brouillon restent le sujet de F01 |

**Sources principales :** [permissions](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/security/ResourcePermissions.java),
[DTO recette](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/dtos/recette/RecetteEcritureDto.java),
[DTO détail](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/dtos/recette/RecetteLectureDto.java),
[mail et unicité](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/service/impl/PersonneServiceImpl.java),
[modification du profil](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/controllers/PersonneController.java),
[dates recette](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/models/Recette.java#L149-L156).

## 5. Améliorations secondaires ciblées

| Priorité | Constat / risque | Amélioration simple | Source |
|---|---|---|---|
| P2 avant front séparé | Origin/Fetch Metadata exigent la même origine ; aucun CORS ouvert | Préférer un proxy du front vers `/api`, ou configurer une liste d'origines de confiance et revoir la politique cookie ; ne pas ouvrir `*` | [AuthOriginFilter:41–54](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/security/AuthOriginFilter.java#L41-L54) |
| P2/P3 | Champs de tri reçus via `Pageable` sans liste blanche applicative | Autoriser des tris publics connus, pagination stable, 400 pour un tri invalide ; éviter tris coûteux ou sur propriétés privées. Le comportement exact dépend de Spring Data, non reproduit | [liste recette](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/controllers/RecetteController.java#L36-L38), [liste générique](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/controllers/commons/CrudControllerSupport.java#L30-L31) |
| P3 | HEAD métier n'a pas les mêmes permissions publiques que GET ; la doc a son exception | Harmoniser pour les ressources publiques, en conservant les contrôles privés des services | [ApiSecurityConfig:46–52](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/security/ApiSecurityConfig.java#L46-L52) |
| P3 | Création concurrente de la première image STANDARD sans unicité dédiée | Accepter les doublons de catalogue ou fournir une identité système unique ; ce n'est pas une prise de propriété | [DefaultImageProvider:18–25](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/service/DefaultImageProvider.java#L18-L25) |
| P3 | Chaque rotation conserve un nouveau refresh en base ; aucune purge ni durée absolue de famille trouvée | Politique de rétention/purge et, si nécessaire, reconnexion après une durée maximale. Conserver assez d'historique pour détecter les rejeux | [RefreshTokenServiceImpl:48–87](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/service/impl/RefreshTokenServiceImpl.java#L48-L87) |
| P3 | Stockage disque et BDD ne forment pas une transaction distribuée | Inventaire/conciliation des orphelins à terme ; compensation actuelle correcte mais arrêt brutal possible | [LocalImageStorage:47–72](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/service/image/LocalImageStorage.java#L47-L72) |
| P3 | Permutation d'étapes à 1000 positions occupées refusée en 409 ; nombreux `flush` possibles | Limite déjà documentée, pas une faille. Ne complexifier l'algorithme que si un besoin réel apparaît | [RecetteContenuUpdater:103–123](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/service/RecetteContenuUpdater.java#L103-L123) |
| P3 | Anciens champs et inconnus JSON ignorés | Documenter les ruptures de contrat ; envisager un refus des inconnus si les erreurs silencieuses du front deviennent fréquentes | [PatchSupport:36–47](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/controllers/commons/PatchSupport.java#L36-L47), [contrat DTO](dto-mappers.md) |

## 6. Ce qui est déjà correctement protégé dans le code

| Protection | Vérification statique |
|---|---|
| Auteur de recette non forgeable par le JSON | DTO d'écriture sans `auteurId`, attribution par `current.reference()`, mapper en liste blanche |
| Propriété des écritures | Contrôles avant et après mutation ; rattacher un enfant à une recette étrangère est refusé |
| Recettes privées/archivées | Lecture directe réservée à l'auteur ; filtrage SQL des listes et de leurs totaux, contenu associé inclus |
| Tableaux imbriqués | Appartenance des IDs et doublons vérifiés ; parent imposé côté serveur ; rollback prévu par transaction ; `null` et validation imbriquée traités à l'entrée |
| Profil/compte distincts | Mail absent du DTO public ; `/auth/me/` cible l'identité courante ; hachage et mot de passe non exposés |
| Historique/favoris privés | Liste limitée au compte courant ; contrôle de l'identité du chemin avant recherche d'une consultation étrangère |
| Images STANDARD et personnelles | Pas de création/édition STANDARD par utilisateur ; sélection d'une image personnelle réservée à son propriétaire même si elle est publique |
| Lecture des fichiers | Même contrôle d'accès que les métadonnées ; pas d'URL directe sur le dossier ; type MIME serveur, `nosniff`, CSP et `no-store` |
| Fichiers envoyés | JPEG/PNG réellement identifiés/décodés, dimensions bornées, pixels recopiés puis réencodés ; SVG/GIF refusés ; noms serveur et contrôle des symlinks |
| JWT | Signature HS256, émetteur et expiration vérifiés ; identité stable ; compte actif rechargé à chaque Bearer ; ancien Basic ignoré sans authentifier |
| Refresh | Aléatoire, hash SHA-256 en base, rotation, révocation de famille, verrou du compte, révocation commitée même après rejet de refresh |
| Protection des routes cookie | HttpOnly/SameSite Strict, contrôle Origin/Fetch Metadata et type JSON ; les cookies ne suffisent pas à modifier les recettes |
| Erreurs publiques | Messages techniques des 500 masqués ; valeurs rejetées et traces non sérialisées ; problèmes métier distingués des erreurs d'authentification |

Ces points ne signifient pas que les scénarios sont tous validés sur PostgreSQL
réel. Le réencodage n'est ni un antivirus ni une anonymisation des personnes dans
les pixels. Aucun rendu HTML du futur front n'a été audité : les textes retournés
doivent être affichés comme du texte ou échappés, pas injectés comme du HTML brut.

## 7. Matrice pratique : ce qui est possible ou non

| Opération | Anonyme | Compte concerné / auteur | Autre compte connecté |
|---|---|---|---|
| Lire recette PUBLIC et ses éléments | Oui | Oui | Oui |
| Lire recette PRIVE/ARCHIVE et ses éléments | 404 indisponible | Oui si auteur | 404 indisponible |
| Créer/modifier une recette | Non | Oui ; auteur imposé à la création | Pas sur la recette d'autrui |
| Modifier un ingrédient directement | Non | Oui si auteur de la recette | Non |
| Lire profil public | Oui, sans mail | Oui, sans mail par cette route | Oui, sans mail |
| Lire données privées de compte | Non | Oui, via `/auth/me/` | Non |
| Lire historiques/favoris | Non | Uniquement les siens | Non, 403 pour le chemin d'autrui |
| Lire une image personnelle non publique | 404 | Oui si propriétaire | 404 |
| Lire une image publique | Oui | Oui | Oui ; cela ne donne pas le droit de la réutiliser si personnelle |
| Modifier image STANDARD | Non | Non via CRUD utilisateur | Non |
| Créer un avis | Non | Sur une recette visible, avec son propre `personneId` | Peut commenter une recette PUBLIC d'autrui, pas usurper quelqu'un |
| Modifier/supprimer un tag global | Non | Non | Non ; création/réutilisation et gestion des liens seulement |

**Comportements à ne pas confondre avec un bug :**

- Un Bearer invalide est refusé même sur une route publique ; sans Bearer, la
  route publique reste accessible. Les routes login/refresh/logout ignorent cet
  ancien Bearer pour permettre le renouvellement.
- Logout révoque le refresh, pas les JWT déjà émis : ils gardent leur validité
  résiduelle, au plus 15 minutes avec la configuration actuelle. Choix documenté.
- Une image déjà téléchargée ne peut pas être « rappelée » quand elle redevient
  privée. Une image partagée avec un profil public reste publique.
- Le message 404 spécifique d'une recette masquée permet d'en déduire l'existence :
  c'est le compromis demandé, pas une dissimulation parfaite.
- En PUT, omettre les tableaux les vide ; en PATCH, les omettre les conserve.
  C'est volontaire mais important pour éviter les pertes de données côté front.

## 8. Vérifications manuelles possibles, non exécutées

Si tu souhaites confirmer les points prioritaires plus tard, quelques appels
Swagger suffisent ; aucun lancement de tests n'est nécessaire pour lire ce rapport.

1. **F03 :** sur un ingrédient à soi, PATCH `{"recetteId":null}` ; vérifier le
   statut réel et confirmer que rien n'est modifié.
2. **F04 :** image personnelle liée seulement à une recette PRIVE ; tenter son
   DELETE, attendre un refus métier et vérifier la conservation du fichier.
3. **F05/F06 :** consulter une recette avec un autre compte, tenter le DELETE par
   son auteur ; refaire aussi le POST d'un favori ou avis déjà existant.
4. **F01 :** deux onglets, ajout dans le premier puis envoi d'un ancien tableau
   dans le second ; vérifier si le nouvel élément est perdu.
5. **F08 :** favori d'une recette ensuite privée ; comparer PATCH `favori:false`
   et DELETE de sa propre consultation.
6. **F09 :** appel d'une route protégée sans jeton ; inspecter les en-têtes de la 401.

Ne pas considérer une réponse 200/201 isolée comme une validation de tous les
droits d'accès, du rollback ou de la concurrence. Le rapport sert à choisir les
prochaines corrections, pas à annoncer une sécurité intégralement validée.
