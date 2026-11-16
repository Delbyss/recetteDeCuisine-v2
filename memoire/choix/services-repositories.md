# Services et repositories (SVC)

Les commons gardent un CRUD générique, enrichi de transactions et de contrôles métier ciblés.
Le document historique repositories-services contient encore des limites désormais dépassées, signalées ci-dessous.

### SVC-01 — Interfaces et implémentations avec commons génériques
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1549](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1549)) ; commit `bde7adf` ; doc [docs/repositories-services.md#rangement](../../docs/repositories-services.md#rangement)
- Choix : Conserver repositories, interfaces de service et implémentations concrètes, injectées par constructeur, avec PK générique Long ou CompositeId2Long. Les interfaces repository étendent BaseRepository.
- Pourquoi : L’utilisateur veut retrouver sa structure classique réutilisable et faire fonctionner les deux sortes de clés partout.
- Code : `BaseRepository` (`repositories.commons`), `AbstractService` (`service.commons`).

### SVC-02 — Transactions de service, lecture readOnly
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1588](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1588)) ; commit `bde7adf` ; doc [docs/repositories-services.md#transactions-et-validation](../../docs/repositories-services.md#transactions-et-validation)
- Choix : Porter les transactions dans les services Spring : lecture readOnly, écritures transactionnelles ; utiliser les beans pour que les transactions héritées s’appliquent.
- Pourquoi : raison non documentée

### SVC-03 — Assemblage et mutation dans la transaction
- Statut : actif
- Source : commit `668e08c` ; doc [docs/repositories-services.md#transactions-et-validation](../../docs/repositories-services.md#transactions-et-validation) ; doc [docs/dto-mappers.md#mapstruct](../../docs/dto-mappers.md#mapstruct)
- Choix : Utiliser createWith pour assembler et updateWith pour modifier l’instance chargée, sans reconstruction d’une entité existante depuis son seul ID.
- Pourquoi : Conserver identité/version et effectuer le mapping des références dans la transaction.

### SVC-04 — Pas de Valid anticipé sur le CRUD en entités
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1588](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1588)) ; commit `bde7adf` ; doc [docs/repositories-services.md#transactions-et-validation](../../docs/repositories-services.md#transactions-et-validation)
- Choix : Retirer Valid des signatures create/update en entités ; valider les entrées DTO séparément et conserver les contraintes JPA à la persistance.
- Pourquoi : Des dates obligatoires sont produites seulement dans PrePersist ; la validation de méthode les rejetterait trop tôt.

### SVC-05 — Absence métier distincte d’une panne
- Statut : actif
- Source : 2026-10-13–14 (session [01-2026-10-12.md, l. 579](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L579)) ; commit `bde7adf` ; doc [docs/repositories-services.md#erreurs-métier-et-techniques](../../docs/repositories-services.md#erreurs-métier-et-techniques)
- Choix : Refuser les IDs absents/incomplets avant repository ; recherche facultative en Optional, ressource requise absente en NotFoundException. Ne pas convertir toute panne de service/repository en absence.
- Pourquoi : L’utilisateur demande 404 pour l’absence et un message public maîtrisé, distinct de la cause technique.

### SVC-06 — Ancien service ResourcePermissions centralisé
- Statut : remplacé par SVC-12
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1437](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1437)) ; commit `c85104f` ; doc [docs/authentification.md#qui-peut-faire-quoi-](../../docs/authentification.md#qui-peut-faire-quoi-)
- Choix : Ancienne implémentation centralisait les droits dans ResourcePermissions et AbstractService. Elle a été supprimée le 04/11.
- Pourquoi : Empêcher les contournements par changement d’auteur, de parent ou d’image ; partager les règles au lieu de les répéter.
- Code : `ResourcePermissions` (`security`), `AbstractService` (`service.commons`).
- Revenir dessus si : Le texte historique docs/repositories-services.md dit encore « droits à traiter », « sans JWT » et DTO communs ; les contrats API/auth plus récents le remplacent sur ces points.

### SVC-07 — Synchronisation des collections dans RecetteContenuUpdater
- Statut : remplacé par API-15
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 2157](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L2157)) ; commit `c85104f` ; doc [docs/dto-mappers.md#mapstruct](../../docs/dto-mappers.md#mapstruct) ; 2026-10-23 (session [12-2026-10-23.md, l. 3](/home/h-delaplace/.local/state/cerveau-recette/sessions/12-2026-10-23.md#L3)) (explication du code déjà commité)
- Choix : Ancien composant de synchronisation des éléments ; supprimé avec le choix de remplacement complet des collections décrit en API-15.
- Pourquoi : Mutualiser la logique des trois types d’élément sans placer leur synchronisation dans chaque mapper.
- Code : `RecetteContenuUpdater` (`service`), `ElementRecetteDto` (`dtos.recette`).

### SVC-08 — Construire le détail DTO dans la transaction
- Statut : à arbitrer
- Source : 2026-11-04 (discussion du jour, open-in-view toujours à vérifier) ; ancien choix commit `c85104f` ; détail V2 non confirmé
- Choix : Le détail et ses collections doivent être vérifiés avec open-in-view dans la V2 ; le chargement exact n’est pas confirmé par l’état mémoire actuel.
- Pourquoi : Éviter de dépendre d’une session JPA ouverte pendant la sérialisation et de charger les collections pour une liste.

### SVC-09 — Ancien catalogue de tags public et sensible à la casse
- Statut : remplacé par SVC-13
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1443](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1443)) ; commit `c85104f` ; doc [docs/authentification.md#tags](../../docs/authentification.md#tags) ; doc [docs/audit-api-securite-2026-10-21.md#4-règles-métier-à-décider--pas-des-vulnérabilités-automatiquement](../../docs/audit-api-securite-2026-10-21.md#4-règles-métier-à-décider--pas-des-vulnérabilités-automatiquement)
- Choix : Ancien choix : nom exact et catalogue de tags public indépendamment des recettes. Il a été remplacé le 04/11 : le tag suit désormais la visibilité des recettes liées, et son nom est normalisé.
- Pourquoi : Un tag partagé ne doit pas être renommé pour toutes les recettes lorsqu’un auteur veut changer le sien.
- Écarté : Renommage ou suppression globale via le CRUD utilisateur — non retenus ; utiliser les liens recette.

### SVC-10 — Purge des tags orphelins différée
- Statut : remplacé par SVC-14
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1443](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1443)) ; commit `c85104f` ; doc [docs/authentification.md#tags](../../docs/authentification.md#tags)
- Choix : L’ancienne décision laissait les tags inutilisés en base, sans purge.
- Pourquoi : La purge n’était acceptée que si elle restait simple et sûre ; la concurrence avec créations, réutilisation et nouveaux liens la rendait non triviale.

### SVC-11 — Ancien mode de requête sans flush prématuré
- Statut : remplacé par API-15
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1336](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1336)) ; non commité ; doc [docs/erreurs-api.md#références-reçues-et-pannes-techniques](../../docs/erreurs-api.md#références-reçues-et-pannes-techniques)
- Choix : Ancien dispositif de contrôle avant mutation, non repris dans le code V2 ; le remplacement complet des listes et le flush d’effacement sont décrits en API-15.
- Pourquoi : Éviter qu’une requête de contrôle enregistre un état partiel, raison de l’ancien mécanisme.



### SVC-12 — Droits explicites dans les repositories et services
- Statut : actif
- Source : 2026-11-04 (discussion du jour, droits l. 110-145) ; commit `a80a39c`
- Choix : Les repositories filtrent lecture et pagination par `findVisible`/`findAllVisible`, réutilisant `RecetteRepository.VISIBLE`. Le service vérifie le propriétaire avant et après mutation, dont l’ancien et le nouveau parent.
- Pourquoi : Les requêtes gardent une pagination correcte et rendent la condition visible à la lecture ; le contrôle service centralise l’écriture.
- Écarté : Criteria/Specifications jugés moins lisibles dans cette discussion ; `@Filter` ne couvre pas `findById` et cache la règle ; RLS trop lourde pour le TP ; `@PostFilter` filtre après pagination.
- Code : `AbstractService`, repositories concernés, `RecetteRepository.VISIBLE`.

### SVC-13 — Tags normalisés et visibles par leurs recettes
- Statut : remplacé par SVC-14
- Source : 2026-11-04 (discussion du jour, règles de tags l. 80-105) ; commit `a80a39c`
- Choix : Normaliser les noms en première lettre majuscule et reste minuscule (`AAA` → `Aaa`), dédupliquer sans tenir compte de la casse, et autoriser lettres (accents français), chiffres et `_` avec au moins une lettre. Les résultats sont filtrés selon les recettes visibles ; un tag orphelin reste en base mais n’est pas listé. Pas de renommage global.
- Pourquoi : Appliquer la demande de casse uniforme et les règles de caractères explicitement données par l’utilisateur, tout en limitant les tags visibles à ceux des recettes consultables.
- Écarté : Espaces, ponctuation, tiret, `&`, et catalogue public de tags orphelins.
- Code : `Tag`, `TagServiceImpl`, `TagRepository`, `RecetteRepository.VISIBLE`.

### SVC-14 — Purge de tag orphelin protégée contre la concurrence
- Statut : actif
- Source : 2026-11-05 (session) ; second audit non commité
- Choix : Les tags ne sont créés que depuis les recettes ; après retrait de liens ou suppression d’une recette, purger ceux qui sont encore inutilisés. Si un tag est réajouté, le conserver. Une FK connue (`fk_recette_tags_tag`) en concurrence devient un 409. La recherche `?nom=` est un préfixe normalisé ; le tri privilégie le nombre de recettes publiques puis le nom (compteur public seulement, retenu pour simplicité). Un tag est visible s’il est lié à une recette publique ou à une recette de l’utilisateur. Le filtre de recette `?tag=` respecte la visibilité : masquage donne une page vide, et un tag est gardé tant qu’une recette privée l’utilise.
- Pourquoi : Nettoyer les tags sans suppression naïve qui ferait perdre un tag réutilisé ; le compteur public a été retenu « au plus simple ».
- Code : `RecetteServiceImpl`, `TagServiceImpl`.
- Revenir dessus si : Confirmer la gestion de la contrainte FK en production PostgreSQL ; le second audit est non commité.

### SVC-15 — Préserver les méthodes communes restaurées après revue
- Statut : actif
- Source : 2026-11-05 (session, revue du diff) ; second audit non commité
- Choix : Conserver dans les services et `AbstractService` les quatre méthodes communes `update`, `delete`, `count` et `existsById` ; elles ont été restaurées dans le diff après revue.
- Pourquoi : L’utilisateur craint l’impact global d’une modification du socle commun. Le changement demandé dans ce cas était de restaurer les méthodes ; seuls les commentaires explicatifs diffèrent.
