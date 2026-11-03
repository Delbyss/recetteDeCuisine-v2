# Erreurs de l'API

Les réponses prises en charge utilisent `application/problem+json` et le
`ProblemDetail` de Spring : `type`, `title`, `status`, `detail`, `instance`.
`type` peut être absent : sa valeur implicite est alors `about:blank` selon la
RFC 9457. Spring 7 le laisse non renseigné par défaut et Jackson omet ce champ ;
un client ne doit donc pas exiger sa présence explicite.
`instance` contient le chemin demandé, sans paramètres de requête. Le statut HTTP
et `status` concordent. Les causes techniques ne sont jamais sérialisées.

## Un format commun, plusieurs chemins légitimes

`GlobalExceptionHandler` traite les erreurs pendant MVC, y compris celles qui
remontent d'un service ou d'un mapper appelé par le contrôleur. Les filtres
Spring Security peuvent échouer **avant MVC** : ils gardent leurs callbacks
`SecurityErrorHandlers`, sans dépendre de `@RestControllerAdvice`.

`ApiProblemResponses` partage la création du problème, les messages génériques
et les en-têtes entre ces deux chemins. Les filtres sérialisent le même objet
avec le convertisseur Spring/Jackson 3, sans fabriquer du JSON à la main.

Un même statut ne signifie pas un traitement en double :

| Origine | Traitement public |
|---|---|
| Exception métier prévue | 400/401/403/404/409, message explicite de notre code |
| Doublon métier connu ou conflit de version/verrou | 409, message adapté sans détail SQL |
| Corps DTO `@Valid` : `MethodArgumentNotValidException` | 400 avec `errors` par champ |
| Paramètres/croisées MVC : `HandlerMethodValidationException` | 400 avec `errors` ; valeur de retour invalide → 500 |
| Validation Jakarta explicite : `ConstraintViolationException`, notamment PATCH | 400 avec `errors` ; violation de retour → 500 |
| JSON absent, malformé, enum/type/format invalide | 400 avec message de format, sans détail du parseur |
| Paramètre HTTP absent ou de type incorrect | 400 avec son nom dans `errors` |
| Authentification/autorisation Security, filtres ou MVC | 401/403 avec message générique commun |
| Erreur MVC native | Statut/en-têtes Spring conservés, notamment 404/405/406/415 |
| Panne technique de service/mapper/BDD ou autre erreur imprévue | 500 générique ; cause dans les logs |

Les méthodes de validation ne sont donc pas interchangeables : elles lisent des
objets d'erreur différents. En revanche, les anciens traitements techniques
séparés service/contrainte SQL étaient redondants : les erreurs non identifiées rejoignent
le même traitement 500 masqué. Les conflits explicitement reconnus ont leur réponse 409.

## Validation et messages publics

Exemple de réponse à un nombre de portions nul ou négatif :

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Les données fournies sont invalides.",
  "instance": "/api/v1/recettes/",
  "errors": [
    {"field": "portions", "message": "Le nombre de portions doit être supérieur à zéro."}
  ]
}
```

`errors` n'est présent que pour les erreurs de validation/paramètres qui peuvent
être décrites par champ. Il ne contient que `InputError(field, message)`, jamais
la valeur rejetée, l'objet Java, la cause ou une trace. Les messages identiques
sont dédupliqués puis triés par champ/message. Une erreur globale utilise `$`
lorsqu'aucun champ précis ne s'applique.

Les contraintes copiées depuis les entités sont lues par le Validator comme
les annotations locales ; le handler n'en redéfinit aucune. Les détails de
validation POST/PUT/PATCH sont décrits dans [le contrat API](api.md).

Les exceptions de `service/commons` conservent leur hiérarchie :

| Exception | Statut |
|---|---|
| `BadRequestException` | 400 |
| `UnauthorizedException` | 401 |
| `ForbiddenException` | 403 |
| `NotFoundException` | 404 |
| `ConflictException` | 409 |

Elles héritent de `BusinessException`. Leur message est **public**, leur cause
optionnelle reste dans les logs. Une raison explicite de `ResponseStatusException`
4xx est également publique. Ne jamais utiliser `cause.getMessage()` pour ces messages.
`ServiceException`, les exceptions techniques et les erreurs MVC 5xx sont masquées.
Une sortie invalide est une erreur serveur, jamais une erreur de saisie client.

## Références reçues et pannes techniques

`JpaEntityReferences`, appelé pendant le mapping dans la transaction du service,
refuse un ID non positif par `BadRequestException`. Il vérifie l'existence avec
un `select 1`, puis utilise `getReference`. Une référence absente produit une
`NotFoundException` publique mentionnant le type et l'ID demandé. La lecture
entité → DTO extrait les ID sans ajouter ce contrôle ni initialiser les proxys.
La requête d'existence utilise `FlushModeType.COMMIT` : elle ne doit pas flusher un état
partiel pendant le mapping, avant les contrôles métier d'ordre, d'appartenance et de droits.

Une panne du métamodèle, de requête ou du mapper ne devient pas une 400/404.
Une `DataIntegrityViolationException` inattendue reste une 500 générique :
une contrainte SQL ne prouve pas un conflit métier. `KnownConflict` centralise les messages
et les seuls noms de contraintes d'unicité reconnus :

| Nom SQL connu | Conflit |
|---|---|
| `uk_personnes_adresse_mail` | Mail déjà utilisé |
| `uk_tags_nom` | Création concurrente d'un tag ; réessayer le POST pour le réutiliser |
| `avis_pkey` | Avis déjà présent pour le couple personne/recette |
| `consultations_pkey` | Consultation déjà présente ; utiliser la modification, pas un nouveau POST |
| `recette_tags_pkey` | Tag déjà associé à la recette |
| `uk_etapes_recette_ordre` | Ordre d'étape déjà occupé dans cette recette |

Les noms `*_pkey` sont attendus pour le schéma PostgreSQL généré actuellement ; un schéma
migré avec d'autres noms doit adapter cette liste explicite. Aucune extraction de données
depuis le texte SQL, aucune conversion générale des contraintes en 409. Les FK inconnues
restent techniques ; les deux FK image sont traitées uniquement dans le contexte DELETE image.

Les services vérifient les doublons de création avant insertion, après les droits, sous le
verrou de la recette. Les POST d'avis/consultation/lien tag restent stricts : jamais d'upsert
ni d'écrasement du contenu existant. Les créations concurrentes sont sérialisées ; les
contraintes SQL restent la dernière protection. L'ordre des étapes est vérifié sans flush
automatique, en excluant l'étape elle-même en mise à jour.

Les exceptions de version optimiste Spring/JPA/Hibernate donnent 409 « Cette ressource a
changé. Actualisez-la avant de réessayer. ». Les échecs de verrou pessimiste/attente de
verrou donnent 409 « Cette ressource est en cours de modification. Réessayez dans un instant. ».
Ces familles sont aussi reconnues lorsqu'elles sont enveloppées au commit. Les pannes SQL,
timeouts de requête non identifiés et autres erreurs inconnues restent des 500.

Ces traitements ne sont pas des préconditions client contre les anciens formulaires : F01
reste distinct. Le contrôle d'existence ne remplace ni les droits ni les contraintes SQL.

## Sécurité et en-têtes

Les erreurs Security 401 utilisent « Authentification nécessaire ou invalide. » ;
les 403 utilisent « Accès interdit. ». Les exceptions métier 401/403 gardent leurs
propres messages publics : elles ne sont pas remplacées par `AuthenticationException`
ou `AccessDeniedException`, qui expriment la sécurité Spring et non toute erreur métier.

La connexion utilise maintenant un JWT Bearer : aucune 401 n'ajoute de challenge
HTTP Basic. Les en-têtes explicitement fournis par Spring restent conservés,
par exemple `Allow` en 405 et `Accept` en 415.

La même sécurité s'applique en `dev` : JWT Bearer lié au compte Personne pour les
requêtes privées. Le refresh cookie n'authentifie jamais une écriture métier.
Login/refresh/logout requièrent JSON et rejettent une origine étrangère (403).
Les mots de passe incorrects/comptes
inconnus donnent le même message 401. Les accès aux ressources d'un autre compte
sont refusés en 403 ; un compte supprimé/archivé ne peut pas conserver ses droits
avec un ancien JWT. Refresh absent/inconnu/expiré/révoqué donne 401 avec effacement
du cookie ; une réutilisation révoque la famille dans une transaction commitée
malgré ce rejet. Les pannes techniques SQL/filtre ne deviennent pas 401 : 500
générique avec cause seulement dans les logs. Voir [le parcours complet](authentification.md).

## Vérification et limites

Tests ciblés : `GlobalExceptionHandlerTest`, `MapperErrorHandlingTest` et
`ApiSecurityErrorsTest`. Ils couvrent validation DTO/Jakarta, paramètres/JSON,
exceptions métier, propagation par un vrai mapper MapStruct (références simulées),
masquage 500, sorties invalides, statuts/en-têtes MVC, filtres 401/403 et profil dev.
Ils n'utilisent pas PostgreSQL et ne prouvent pas la persistance réelle.

Validation du 23/10/2026 : suite complète **252 tests, aucun échec/erreur/skipped**.
`ApiConflictsTest` exerce aussi les contrôleurs/services et contraintes H2 : doublons sans
écrasement, ordres d'étapes occupés (POST/PATCH/PUT/déplacement) et trois doubles POST
concurrents avec un seul 201 et un 409. `GlobalExceptionHandlerTest` vérifie les noms
SQL connus par simulation et les conflits de verrou/version directs ou enveloppés.
Les noms de contraintes du PostgreSQL utilisateur et sa concurrence ne sont pas validés à l'exécution.

Les uploads images ajoutent 400 pour format/contenu invalide et dimensions
excessives, 413 pour taille excessive, 409 pour suppression d'une image utilisée.
Les pannes de fichier restent des 500 génériques, sans chemin interne exposé.
Voir [les limites et droits des images](images.md).

Vérification du 21 octobre 2026 : `sh mvnw -B -Djava.io.tmpdir=/tmp/opencode clean verify` réussi avec
204 tests, aucun échec/erreur/skipped et JAR construit. Les suites
`JwtAuthenticationTest`, `JwtUtilsTest`, `PersonneAuthenticationTest` et `ResourcePermissionsTest`
couvrent aussi connexion/JWT/refresh/confidentialité/propriété. Les transactions
du refresh sont testées sur H2 mémoire par `RefreshTokenPersistenceTest`, sans PostgreSQL.

Commande de vérification ciblée :

```sh
cd back/recetteCuisine
sh mvnw -B -Dtest=GlobalExceptionHandlerTest,MapperErrorHandlingTest,ApiSecurityErrorsTest test
```

Ce contrat ne couvre pas les réponses émises directement par un proxy/conteneur.
Une réponse déjà envoyée ou une connexion inutilisable ne peut pas être réécrite
par MVC en `ProblemDetail`.
