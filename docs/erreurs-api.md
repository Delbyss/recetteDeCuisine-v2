# Erreurs API — V2

Contrat relu le 10 novembre 2026. `api/erreurs/GlobalExceptionHandler` traite MVC ; `auth/config/SecurityErrorHandlers` traite les filtres avant MVC. `ApiProblemResponses` partage le format et les messages techniques génériques.

## Format

Réponse `application/problem+json`, `ProblemDetail` : `title`, `status`, `detail`, et `instance` lorsque renseigné. Ne pas exiger `type` explicitement : `about:blank` est la valeur implicite du format. Le statut HTTP doit correspondre à `status`.

Pour les erreurs de saisie localisées, `errors` contient des objets `{field,message}`, sans valeur rejetée ni trace technique. Les doublons sont retirés et les erreurs triées.

```json
{"title":"Bad Request","status":400,"detail":"Les données fournies sont invalides.","errors":[{"field":"portions","message":"Le nombre de portions doit être supérieur à zéro."}]}
```

## Statuts

| Origine | Statut |
|---|---|
| DTO invalide, PATCH invalide, JSON illisible, paramètre de mauvais type, partie multipart manquante | 400 |
| Authentification absente/invalide ou refresh rejeté | 401 |
| Propriété/droit métier refusé, origine interdite | 403 |
| Ressource absente ou masquée | 404 |
| Méthode inexistante sur une route connue | 405 |
| Conflit métier connu, gel, ancienne version ou verrou reconnu | 409 |
| Fichier trop volumineux | 413 |
| Type de contenu non accepté par MVC | 415 |
| Mail modifié ou changement de mot de passe non disponible | 501 |
| Erreur technique non reconnue | 500 générique, cause journalisée |

Exceptions métier actuelles : `BadRequestException`, `ForbiddenException`, `NotFoundException`, `ConflictException`, `ContentTooLargeException`, `NotImplementedException`. Leurs messages sont publics ; leurs causes ne sont pas sérialisées. L'authentification utilise les exceptions Spring Security, pas une exception métier `UnauthorizedException`.

POST/PUT utilisent les erreurs `@Valid`. PATCH utilise `ConstraintViolationException`. Le handler actuel ne définit pas les anciens traitements spécifiques de validation de méthode/retour mentionnés dans la V1 : ne pas promettre une distinction supplémentaire absente du code.

## Conflits SQL connus

`KnownConflict` reconnaît explicitement :

| Contrainte | Sens |
|---|---|
| `uk_personnes_adresse_mail` | Mail déjà utilisé |
| `uk_personnes_pseudo` | Pseudo déjà utilisé |
| `uk_tags_nom` | Création concurrente d'un tag |
| `fk_recette_tags_tag` | Tag modifié/supprimé pendant son association |
| `avis_pkey` | Un avis par personne/recette |
| `favoris_pkey` | Ajout concurrent d'un favori |
| `recette_tags_pkey` | Association de tag dupliquée |
| `uk_etapes_recette_ordre` | Ordre d'étape dupliqué |

Les causes sont recherchées dans la chaîne d'exceptions, y compris au commit. Contraintes inconnues → 500 ; pas de conversion générale des erreurs SQL en 409. Les FK d'image ne figurent pas dans cette liste actuelle. Le contrôle `Img.utilisee` produit un 409 métier avant suppression, mais ne prouve pas le comportement de toute course concurrente avec une nouvelle référence.

La version client facultative est comparée dans `CrudControllerSupport`; les conflits optimistes JPA/Hibernate et les exceptions de verrou reconnues donnent aussi 409. Il n'existe pas de verrou parent commun garantissant la sérialisation de toutes les écritures de recette.

Les vues utilisent `ON CONFLICT` PostgreSQL : un second POST est accepté et actualise la date. Les avis restent stricts : un second POST ne remplace pas l'avis.

## Références et sécurité

Une référence reçue invalide/inexistante est distincte d'une panne de mapping ou SQL. Les contrôles d'existence ne remplacent pas les droits.
Les filtres et MVC gardent les messages génériques d'authentification/erreur interne. Les réponses MVC natives conservent leurs en-têtes, notamment `Allow` en 405. Pas de challenge HTTP Basic ajouté.

Les erreurs émises par un proxy/conteneur, ou après envoi de la réponse, ne sont pas garanties par ce handler.

## Vérification

Les anciens tests `GlobalExceptionHandlerTest`, `ApiConflictsTest`, etc. d'octobre ont été retirés avec la V1. La suite actuelle et ses limites sont décrites dans [tests](tests.md). Un statut attendu ne prouve ni l'absence d'écriture partielle ni le contenu de l'erreur : ces points nécessitent des assertions distinctes.
