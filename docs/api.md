# API — structure CRUD minimale

Les contrôleurs sont sous `controllers/`. Ils délèguent au CRUD et aux mappers.
Les services appliquent les droits de propriété avec `ResourcePermissions`.
Le handler MVC et les filtres Security partagent le format de réponse décrit
dans [le contrat des erreurs](erreurs-api.md).

## Consulter la documentation

- Swagger UI : `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON : `http://localhost:8080/v3/api-docs`
- OpenAPI YAML : `http://localhost:8080/v3/api-docs.yaml`

Les GET de contenus et profils publics sont accessibles sans connexion ; les
consultations et `/api/v1/auth/me/` sont privés. L'inscription et la connexion
sont publiques. Les écritures nécessitent ensuite le JWT Bearer et les droits
sur la ressource. Login/refresh/logout exigent JSON et une origine autorisée ;
aucune session HTTP ni ancienne route `auth/csrf/`. Le profil `dev` ne contourne pas ces
protections. Voir [authentification et autorisations](authentification.md).

Pour compiler et copier les annotations des DTO avant un lancement : `mvn process-classes` dans le
backend. Un redémarrage réel reste à la main de l'utilisateur : la configuration
actuelle `create-drop` peut supprimer/recréer les tables.

## Routes — slash final dans la convention du projet

### État et visibilité des recettes

`etat` remplace le booléen `archive` **uniquement pour les recettes** :
`PUBLIC`, `PRIVE` ou `ARCHIVE`. Il est obligatoire en POST/PUT, sans valeur par
défaut ; en PATCH, seules les propriétés présentes sont validées, donc un état
absent est conservé, mais `null` est refusé. L'auteur provient du compte JWT :
`auteurId` est uniquement en lecture, absent des DTO d'écriture et de modification.

Une recette PUBLIC est consultable par tous. PRIVE/ARCHIVE restent consultables
par leur auteur uniquement. Les listes et leurs totaux sont filtrés en SQL avant
pagination : recettes publiques + recettes du compte connecté. Les ingrédients,
étapes, ustensiles, liens de tags et avis suivent la visibilité de leur recette.
Une consultation directe non autorisée renvoie **404** avec le détail
`Cette recette n'est pas disponible.` ; une recette inexistante garde son message
habituel. Le message ne distingue pas privé et archivé, mais permet de déduire
qu'une recette existe : compromis demandé, pas une dissimulation d'existence.

Exemple de création (JWT requis) :

```json
{"titre":"Ma soupe","categorie":"PLAT","etat":"PRIVE","portions":2,"imgId":1}
```

Une image personnelle liée uniquement à une recette PRIVE/ARCHIVE n'est pas
publique ; un profil ou une autre recette PUBLIC peut toujours la rendre publique.

### Première publication, contenu figé et suppression

La recette expose une seule date métier : `datePublication`, dans le résumé et le détail,
en lecture seule. Elle remplace `dateCreation`/`dateModification` pour les recettes uniquement.
Elle est nulle tant que la recette n'a jamais été publique. `RecettePublication` la renseigne
côté serveur au premier passage en PUBLIC, y compris à la création, et elle n'est jamais
effacée ni actualisée lors d'un retrait/restauration. Une date envoyée par le client est ignorée.

Une recette jamais publiée reste modifiable. Une recette déjà publiée a son contenu figé :
texte, catégorie, durées, portions, conseils, auteur, image, ingrédients, étapes, ustensiles et
liens de tags. Le gel reste valable lorsqu'elle redevient PRIVE ou ARCHIVE. Les changements
de contenu donnent **409** : « Une recette déjà publiée ne peut plus être modifiée. Créez une
nouvelle recette pour proposer une autre version. » Les routes individuelles des enfants
appliquent la même règle, sur l'ancien et le nouveau parent en cas de déplacement.
Les avis et les favoris restent des activités indépendantes, pas du contenu figé.

Le changement d'état seul reste autorisé à l'auteur : `PATCH {"etat":"ARCHIVE"}` pour retirer,
`PATCH {"etat":"PUBLIC"}` pour restaurer. Un PATCH vide ou des valeurs réellement identiques
restent acceptés sur la recette ; un PUT doit conserver tout le contenu, tableaux compris.
Une création PUBLIC doit donc déjà contenir le contenu souhaité : les ajouts ultérieurs sont refusés.
Aucun endpoint de copie/duplication n'est ajouté : le client peut préparer une nouvelle création.

`DELETE /recettes/{id}/` conserve la réponse **204**, mais dépend de la première publication :
- jamais publiée : suppression physique, avec ingrédients/étapes/ustensiles et liens de
  tags/avis/consultations ; comptes, tags globaux et images ne sont pas supprimés ;
- déjà publiée : passage à ARCHIVE, sans supprimer le contenu ni les favoris/avis/liens.

Les mutations de recette et d'enfants prennent le même verrou pessimiste sur le parent,
avec contrôle de sa version déjà chargée, pour ne pas ignorer une publication concurrente.
Un état serveur devenu périmé renvoie 409 et demande une actualisation. Cela ne remplace pas une précondition client
contre les anciens formulaires de brouillon (point F01 de l'audit).

TODO : une recette archivée conserve sa référence `img`, qui continue à empêcher la
suppression de l'image. Aucun nettoyage automatique ni changement de bibliothèque/rôles d'images.
Le remplacement du fichier d'une image liée à une recette déjà publiée est refusé en 409,
même si cette recette est désormais privée ou archivée, pour ne pas contourner le gel de sa photo.

### Recette complète et tableaux d'éléments

- `GET /recettes/` : page de `RecetteResumeDto` (ID/version, titre, description,
  catégorie, état, portions, auteur et image), sans chargement des collections.
- `GET /recettes/{id}/` : `RecetteLectureDto`, avec ingrédients, étapes et
  ustensiles complets (ID + texte, et `ordre` pour les étapes).
- POST/PUT/PATCH renvoient aussi le détail complet. Les éléments sont synchronisés
  dans la même transaction que la recette : aucune création/modification partielle
  n'est conservée en cas d'échec. Le DTO de réponse est assemblé dans la transaction,
  sans dépendre d'une session JPA ouverte pendant la sérialisation.
- Les routes individuelles existantes `/ingredients/`, `/etapes/`, `/ustensiles/`
  restent disponibles avec leurs contrôles de propriété/visibilité et le gel après publication. Pas de nouvelle
  route `/recettes/{id}/ingredients/` ni de lien de navigation ajouté dans les JSON.

Création groupée (l'auteur vient du JWT, aucun `recetteId` à répéter) :

```json
{
  "titre": "Crêpes",
  "categorie": "DESSERT",
  "etat": "PRIVE",
  "portions": 4,
  "imgId": 1,
  "ingredients": [{"texte": "250 g de farine"}, {"texte": "3 œufs"}],
  "etapes": [{"ordre": 1, "texte": "Mélanger les ingrédients."}],
  "ustensiles": [{"texte": "Un saladier"}]
}
```

Pour les recettes jamais publiées, chaque tableau fourni représente **la collection complète souhaitée**, pas un
ajout incrémental. Sans ID, un élément est créé ; avec ID, il est modifié en
conservant son identité. Un ancien ID absent du tableau est supprimé. Les IDs
dupliqués ou étrangers à la recette sont refusés en 400, sans déplacer un élément
d'une autre recette. À la création, aucun ID d'élément existant n'est accepté.

| Tableau | POST/PUT | PATCH |
|---|---|---|
| Absent | Vide (PUT retire donc les anciens éléments) | Collection inchangée |
| `[]` | Collection vide | Tous les éléments de cette collection sont supprimés |
| Liste d'objets | Remplacement complet | Remplacement complet |
| `null`, élément nul ou objet invalide | 400 | 400, avant chargement de la recette |

Le texte complet est obligatoire dans chaque objet fourni, même en PATCH ; un
objet du tableau n'est pas lui-même un PATCH partiel. Les contraintes proviennent
des entités et sont copiées sur les DTO imbriqués ; `@Valid` les applique aussi
dans un PATCH, uniquement pour les propriétés présentes du payload partiel.

Les étapes sont renvoyées par ordre croissant ; `ordre` est explicite, unique et
compris entre 1 et 1000. Les changements d'ordre utilisent une position temporaire
libre dans cette plage pour préserver la contrainte SQL sans recréer les IDs.
Cas limite : si les 1000 positions sont occupées et qu'un échange d'ordre est
demandé sans retirer d'étape, réponse 409 ; libérer une position avant de réessayer.
Ingrédients et ustensiles sont lus par ID croissant ; leur position dans le tableau
n'est pas une donnée d'ordre persistée. La suppression physique d'une recette jamais publiée
supprime ces trois collections et ses liens d'activité/tags, pas les ressources partagées.

Exemple de PATCH : conserve/modifie l'ingrédient 12, ajoute un nouvel ingrédient,
supprime les anciens ingrédients omis et tous les ustensiles, sans toucher aux étapes :

```json
{"ingredients":[{"id":12,"texte":"300 g de farine"},{"texte":"4 œufs"}],"ustensiles":[]}
```

Toutes les bases ci-dessous commencent par `/api/v1/` et se terminent par `/` :

| Collection | Identifiant de l'élément |
|---|---|
| `recettes/` | `{id}/` |
| `personnes/` | `{id}/` |
| `images/` | `{id}/` |
| `ingredients/` | `{id}/` |
| `etapes/` | `{id}/` |
| `ustensiles/` | `{id}/` |
| `tags/` | `{id}/` |
| `recette-tags/` | `{recetteId}/{tagId}/` |
| `avis/` | `{personneId}/{recetteId}/` |
| `consultations/` | `{personneId}/{recetteId}/` |

- GET collection : liste paginée (`page`, `size`, `sort`), réponse `PagedModel`.
- GET élément : DTO de réponse.
- POST collection : création, réponse 201 avec DTO. Le POST Personne crée un compte
  avec mot de passe haché.
- PUT élément : remplacement des seuls champs éditables, réponse 200.
- PATCH élément : modification partielle, réponse 200.
- DELETE élément : réponse 204 ; suppression physique sauf recette déjà publiée, qui est archivée.

Exception Tags : GET et POST seulement. POST réutilise le tag de même nom exact
(200), ou le crée (201). Ni PUT, ni PATCH, ni DELETE global. Les liens
`recette-tags/` permettent d'ajouter ou retirer un tag de sa propre recette.
Les tags devenus inutilisés ne sont pas encore purgés automatiquement.

Les PK des associations sont celles du chemin. Des FK différentes dans le corps
d'un PUT/PATCH sont refusées (400), pas utilisées pour modifier l'identité.
En PATCH, une composante d'identité explicitement nulle est également refusée ;
son absence est autorisée. `Consultation.favori` ne peut pas recevoir null, car
l'entité porte un booléen primitif ; `false` reste une valeur valide.

## DTO par contrat d’opération

Un dossier par ressource contient les contrats indépendants `*LectureDto`,
`*EcritureDto` et `*ModificationDto`, sans parent métier `*CommunDto`.
Chaque contrat déclare ses champs ; les contraintes sont copiées automatiquement
depuis les entités, sans recopie manuelle des règles métier de base.
POST/PUT prennent le même DTO d’écriture et imposent les obligations ; PATCH
utilise un DTO dont les propriétés sont facultatives dans la documentation.
POST/PUT utilisent `@Valid`, sans groupes CRUD. PATCH valide seulement les
propriétés JSON présentes avec les contraintes du DTO de modification.
Les différences de contraintes restent explicites dans chaque DTO.

Les dates techniques et l’archivage sont exposés par la lecture. ID/version restent
hérités en lecture seule JSON. Les relations sont des identifiants à consulter via
leurs routes. Le POST Personne utilise `PersonneInscriptionDto`, qui ajoute le mot
de passe en écriture seule ; il est absent des contrats de réponse et de mise à jour.
`PersonneLectureDto` est un profil public sans mail. `PersonneCompteDto` expose
les informations privées du seul compte connecté via `auth/me/`. Login/refresh
retournent `TokenDto` et un en-tête `Authorization: Bearer …`, avec le refresh
uniquement dans un cookie HttpOnly (jamais dans le JSON).

**PUT** exige la forme complète éditable ; un facultatif absent/null est effacé.
**PATCH** reste en `application/json`, pas en JSON Merge Patch : champ absent
→ inchangé ; champ présent avec null → effacé si ses contraintes l'autorisent.
Un titre absent est accepté, un titre null/blanc/trop court est refusé.
`{}` conserve l'état existant. ID/version sont en lecture seule ; les champs
inconnus (dont dates, archive et hachage absents du contrat de modification)
suivent la politique Jackson actuelle : ignorés.

`PatchSupport` désérialise et valide uniquement les propriétés présentes et
désérialisables, en tenant compte des noms JSON et alias, avant tout appel au
service. Une entrée mal typée ou une valeur invalide donne une 400, même si
l'identifiant du chemin n'existe pas. Ensuite `updateWith` charge l'entité une
seule fois (404 si absente), le mapper initialise un `ModificationDto` depuis
l'état existant, puis Jackson `readerForUpdating` y applique le JSON. Le mapper
recopie l'état assemblé, nulls éditables compris. Il n'y a aucune seconde
validation complète après assemblage : les contrôles avancés restent à définir
explicitement dans les contrôleurs, sans cascade ni contrainte de classe ajoutée.

Les mappers modifient une instance chargée dans `updateWith`, transactionnelle :
ID, version, dates, collections, archive et hachage existants ne sont pas remplacés.
`createWith` assemble les références dans la transaction de création. Cela ne
remplace pas des politiques métier ni la vérification d'autorisations.
`AbstractService` vérifie désormais les droits avant/après mutation et avant
suppression ; une référence d'image doit être STANDARD ou personnelle à soi.
L'accès public à une image personnelle est dérivé de son utilisation, pas d'un
choix libre de visibilité. Voir [les images et fichiers](images.md).

## OpenAPI et vérification

Les types déclarés et les annotations de corps PATCH génèrent des schémas distincts
pour lecture, écriture et modification. Malgré le corps technique `JsonNode`,
chaque PATCH référence explicitement son `ModificationDto`. POST et PUT référencent le même schéma
d’écriture (sauf inscription Personne). Les tailles/bornes restent documentées et
le DTO de modification ne rend aucun attribut obligatoire. Il n’y a plus de schéma
`*DtoPartial` construit globalement ni de stratégie `ALWAYS`.
`OpenApiConfiguration` enregistre `DtoModelResolver` et les codes POST 201 et DELETE 204.
Le résolveur documente la nullabilité depuis les contraintes et applique
`@GlobalSchema(requiredMode = ...)` comme défaut de présence de toute la classe.
Un `@Schema(requiredMode = REQUIRED ou NOT_REQUIRED)` local prime. Required et
nullabilité restent indépendants, en OpenAPI 3.0 comme en 3.1.

Les tests MVC/MockMvc utilisent les vrais contrôleurs, mappers, Validator et
Springdoc, avec services simulés et auto-configurations JDBC/JPA/Liquibase exclues.
Aucun serveur réseau ni PostgreSQL de l'utilisateur n'est démarré/utilisé.
Ils vérifient les chemins CRUD, PUT/PATCH disponibles, la validation, l'identité composée,
les JSON/YAML OpenAPI et la page Swagger UI. Ce n'est pas un test de persistance.
Le titre de Recette garde ses contraintes de 3 à 150 caractères et `NotBlank`
dans l'entité et les trois DTO. Les tests distinguent présence, null explicite,
valeurs false/0, refus avant service et absence de validation complète finale.
Vérification du 21 octobre 2026 : `sh mvnw -B -Djava.io.tmpdir=/tmp/opencode clean verify`, 204 tests réussis,
aucun échec/erreur/skipped et JAR construit, sans PostgreSQL.
`JwtAuthenticationTest` utilise en plus les vrais filtres, JWT, authentification,
rotation et services, avec repositories simulés. `RefreshTokenPersistenceTest`
teste les vrais commits, révocations, expirations et rotations concurrentes sur
H2 mémoire isolé ; aucun PostgreSQL n'est utilisé. La construction des
repositories et requêtes JPA est contrôlée hors ligne par le test de mapping Hibernate.
`ImageApiTest` teste en plus de vrais fichiers et transactions H2 isolés,
les droits et l'accès public automatique ; `ImageSanitizerTest` les formats et limites.

Limite observée : Springdoc 3.1.0 émet encore des WARN de clonage `JsonSchema[type]`
sur certaines métadonnées ; les endpoints de documentation et les bornes testées
fonctionnent. Les cas avancés et la suppression de ces WARN restent à examiner.

## Erreurs HTTP

Voir [le contrat des erreurs](erreurs-api.md) : messages de validation par champ en
400, exceptions métier explicites 400/401/403/404/409, erreurs techniques masquées en
500. Les filtres de sécurité renvoient aussi des erreurs JSON.

Les créations d'avis, de consultations et de liens de tags sont strictes : un doublon
donne 409 et ne modifie pas l'existant. Un ordre d'étape occupé et les conflits de version
ou de verrou identifiés donnent aussi 409 avec un message adapté ; les erreurs SQL
inconnues restent des 500. Voir [les conflits connus](erreurs-api.md#références-reçues-et-pannes-techniques).

## Inscription

`POST /api/v1/personnes/` est public, sans JWT ni session anonyme préalable.

```json
{"pseudo":"test", "adresseMail":"test@example.com", "motDePasse":"Test1234!"}
```

`imgId` est facultatif à l'inscription : sans choix, `img` reste `null`. Un ID fourni doit exister et être visible
(sinon 404), puis être STANDARD (sinon 403). Les chemins de stockage internes ne
sont jamais acceptés dans les DTO ni exposés dans les réponses.
Mot de passe obligatoire, minimum 8 caractères, maximum 72 octets UTF-8 pour BCrypt.
Le POST valide le groupe `Default`. Le service enregistre uniquement le hachage
BCrypt avec sel aléatoire. Le `PasswordEncoder` partagé sert aussi à la connexion.
La réponse est un profil public distinct du DTO d'entrée ; PUT/PATCH ne changent
pas le mot de passe et conservent le hachage existant.
Le mail est normalisé (espaces périphériques retirés, minuscules), unique en base.
Les doublons identifiés donnent 409, y compris la contrainte SQL nommée.
L'inscription ne connecte pas automatiquement : appeler ensuite `auth/login/`.
