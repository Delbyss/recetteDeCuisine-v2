# API backend — contrats V2

Référence relue dans le code le 10 novembre 2026. Les audits datés d'octobre décrivent la V1 ; ils ne définissent pas les contrats actuels.

## Documentation et routes

Swagger UI : `/swagger-ui/index.html` ; OpenAPI : `/v3/api-docs` et `/v3/api-docs.yaml`.
Les routes métier commencent par `/api/v1/` et suivent la convention du slash final.

| Route relative | Méthodes disponibles |
|---|---|
| `personnes/` | GET, POST (inscription publique) |
| `personnes/{id}/` | GET, PUT, PATCH |
| `personnes/{id}/mot-de-passe/` | PUT : fonctionnalité non implémentée, 501 |
| `recettes/` | GET, POST |
| `recettes/{id}/` | GET, PUT, PATCH, DELETE |
| `recettes/{id}/avis/` | GET, POST |
| `recettes/{id}/avis/{personneId}/` | GET, PUT, PATCH, DELETE |
| `recettes/{id}/commentaires/` | GET, POST |
| `recettes/{id}/commentaires/{commentaireId}/` | DELETE |
| `recettes/{id}/vue/` | POST |
| `recettes/{id}/favori/` | GET, PUT, DELETE |
| `favoris/` | GET |
| `consultations/`, `consultations/{recetteId}/` | GET |
| `tags/`, `tags/{id}/` | GET |
| `images/` | GET, POST multipart |
| `images/{id}/` | GET, DELETE |
| `images/{id}/fichier/` | GET |
| `auth/login/`, `auth/refresh/`, `auth/logout/` | POST JSON |
| `auth/me/` | GET |

Les anciennes routes globales d'avis, d'ingrédients, d'étapes, d'ustensiles et de liens recette-tag ont été retirées. Pas de suppression de compte ni de remplacement de fichier image.

## Visibilité, identité et pagination

- Une recette est `PUBLIC` ou `PRIVE`. `ARCHIVE` n'existe plus.
- Lecture : recettes publiques et celles du compte connecté ; ressource masquée → 404.
- Écriture : propriétaire seulement ; une ressource visible appartenant à autrui → 403.
- Auteur de recette, auteur d'avis/commentaire et propriétaire d'image proviennent de l'identité connectée, pas du JSON.
- Profils publics sans mail ni mot de passe ; le mail du compte est accessible par `auth/me/`.
- Historique et favoris : ceux du compte connecté, sur des recettes encore visibles.
- Les listes sont filtrées en requête, avant pagination. `page`, `size`, `sort` ; taille plafonnée à 100.
- Réponse paginée : `content` et `page` (`size`, `number`, `totalElements`, `totalPages`).
- Tri : seulement les champs simples exposés par le DTO et présents dans l'entité ; une relation `auteurId` devient `auteur.id`. Un tri interdit donne 400.
- Recettes : filtres `auteurId` et `tag` combinables. Tags : `nom` recherche un préfixe normalisé, `_` et `%` sont échappés ; tri par défaut selon le nombre de recettes publiques.

## Première publication, contenu figé et suppression

`datePublication` est fixée par le serveur au premier état PUBLIC, y compris dès la création. Elle reste ensuite identique, même après retour en privé puis republication.

**Le premier avis, et non la publication, fige le contenu.** Tant qu'il reste un avis : seuls les changements d'état sont permis. Un changement scalaire réel (titre, description, catégorie, durées, portions, conseils, image) donne 409 ; renvoyer la même valeur scalaire reste accepté. Toute liste fournie déclenche un remplacement et est refusée, même identique. Un PUT fournit aussi les listes vides par défaut : sur une recette notée, il est donc refusé en 409. Ce comportement doit rester explicite pour le client.

Supprimer le dernier avis dégèle la recette. Un commentaire ne la fige pas.
DELETE supprime physiquement la recette et ses enfants/activités/liens ; comptes et images partagés restent présents. Les tags devenus inutilisés sont purgés.

## Recette complète et tableaux d'éléments

GET collection renvoie `RecetteResumeDto` sans collections ; GET détail et les écritures renvoient `RecetteLectureDto` avec ingrédients, étapes, ustensiles et tags.

```json
{"titre":"Crêpes","categorie":"DESSERT","etat":"PRIVE","portions":4,"ingredients":[{"texte":"250 g de farine"}],"etapes":[{"ordre":1,"texte":"Mélanger"}],"ustensiles":[{"texte":"Fouet"}],"tags":["dessert"]}
```

| Tableau | POST/PUT | PATCH |
|---|---|---|
| Absent | Vide ; PUT retire les anciens éléments | Inchangé |
| `[]` | Vide | Vide |
| Liste | Remplacement complet | Remplacement complet |
| `null`, élément nul, objet invalide | 400 | 400 |

Chaque liste fournie est supprimée/recréée ; les identifiants des enfants changent. Les ID d'enfants envoyés ne servent pas à fusionner ni déplacer des éléments. Le texte complet est obligatoire dans chaque objet, même en PATCH. Étapes triées par `ordre`, unique dans la recette, de 1 à 1000 ; ingrédients et ustensiles lus par ID croissant.

Limites : 50 ingrédients, 50 étapes, 30 ustensiles, 10 noms de tags. Les tags normalisés identiques sont réunis. Les écritures sont transactionnelles : un échec doit annuler aussi les modifications déjà flushées.

## PUT, PATCH et validation

POST/PUT valident le DTO complet. PUT efface les champs facultatifs omis.
PATCH reçoit un objet `application/json` : absent → inchangé ; null explicite → effacé si autorisé, sinon 400. `{}` est accepté. Le DTO de modification (`DtoModification`, interface `SuiviPresenceChamps`) retient les champs présents dans le JSON : `@Valid` ne vérifie qu'eux (y compris les éléments imbriqués, vérifiés en entier), avant chargement par le service ; le mapper ne recopie qu'eux. Les contrôles métier et la validation JPA restent distincts.

Les textes JSON sont normalisés/nettoyés avant validation, sauf `@TexteBrut` (notamment les mots de passe). Une chaîne vide après nettoyage devient null. Les paramètres d'URL ne passent pas par ce désérialiseur.

`version` est une précondition client **facultative** en PUT/PATCH : différente de la version chargée → 409 ; absente/null → pas de comparaison client. Les mappings ne permettent pas de choisir la version enregistrée. Remplacer une collection force aussi l'incrément de version du parent. Les tests séquentiels de vieille version ne prouvent pas toute la concurrence entre transactions.

## Avis, commentaires, vues et favoris

- Avis : étoiles 1–5, texte facultatif, un par personne/recette ; pas sur sa propre recette. Second POST → 409 sans écrasement. Seul son auteur peut modifier/supprimer, à condition que la recette reste visible. `dateAvis` suit la dernière modification. Moyenne arrondie à une décimale, null sans avis.
- Commentaires : plusieurs par personne, sur sa propre recette également ; pas de modification. DELETE efface le texte et marque `supprime=true`, en conservant la ligne.
- Vues : POST explicite, connecté, pas sur sa propre recette. Upsert PostgreSQL : une ligne par personne/recette, dernière date actualisée. Un GET ne compte pas une vue.
- Favoris : indépendants des vues, sa propre recette permise. PUT et DELETE idempotents séquentiellement. Retirer son favori reste possible même si la recette n'est plus visible ; GET/ajout exigent sa visibilité.

## Sources et vérification

Code sous `api/controllers/`, `api/dtos/`, `api/mappers/`, `service/`, `persistance/repositories/` du package `cdad.projet.recettecuisine`.
Voir [DTO/mappers](dto-mappers.md), [authentification](authentification.md), [images](images.md), [erreurs](erreurs-api.md) et [tests](tests.md). La documentation décrit les contrats lus dans le code ; seuls les résultats d'exécution datés constituent une validation dynamique.
