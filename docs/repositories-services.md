# Services et repositories — V2

État relu le 10 novembre 2026. Racine Java : `cdad.projet.recettecuisine`.

## Organisation

- `persistance/repositories/` : accès JPA, filtrage SQL de visibilité et pagination.
- `service/` : interfaces et implémentations côte à côte, règles métier et transactions.
- `recette/`, `associations/`, `commons/` se retrouvent dans les couches concernées ; services d'images dans `service/img/`.
- `AbstractService<T, PK, R>` partage le CRUD ; `FavoriServiceImpl` utilise un contrat spécialisé sans CRUD de modification inutile.

## Droits

Les lectures passent par `findVisible`/`findAllVisible`. Les requêtes réutilisent `RecetteRepository.VISIBLE` quand la visibilité dépend d'une recette.
Les écritures passent par `proprietaire`, puis les hooks `requireModifiable`, `prepareCreate`, `prepareUpdate`, `prepareSave`, `prepareDelete`.
`updateWith` contrôle le propriétaire avant et après mutation.

Les implémentations par défaut de visibilité ne filtrent rien et `proprietaire` renvoie null : chaque service concret doit définir les règles nécessaires. `count()` et `existsById()` sont des opérations globales de repository, pas des recherches filtrées ; ne pas les exposer comme des listes publiques.

## Transactions

Lectures `readOnly=true`, écritures transactionnelles via les beans Spring.
`createWith(Supplier)` assemble dans la transaction ; `updateWith(id, Consumer)` modifie l'instance chargée.
La validation HTTP est distincte de la validation JPA après callbacks. Les dates techniques sont fixées côté serveur.

Le remplacement de contenu d'une recette efface/recrée les listes fournies, avec un flush intermédiaire pour libérer les ordres d'étapes. L'ensemble doit être annulé au rollback. Les tags sont liés puis les anciens tags inutilisés sont purgés. Les conflits connus sont traduits en 409.

Le mapping DTO des réponses se fait actuellement dans les contrôleurs, après l'appel de service ; ne pas affirmer qu'il est entièrement exécuté dans la transaction du service. La dépendance aux chargements différés et les performances restent à vérifier séparément.

## Concurrence et limites

`@Version` protège les écritures JPA ; une version client facultative est comparée par le support CRUD. Les remplacements de listes forcent l'incrément de la recette.
Les vues utilisent un upsert PostgreSQL. Le refresh utilise un verrou SQL du compte. Ne pas en déduire un verrou parent commun à toutes les écritures recette/avis : ce n'est pas le mécanisme actuel.

Absence → 404 ; panne technique → 500 générique ; contrainte SQL reconnue/version/verrou → 409. Voir [erreurs](erreurs-api.md).

Les anciens résultats de tests CRUD/H2 d'octobre appartiennent à la V1. Suites présentes et limites : [tests](tests.md).
