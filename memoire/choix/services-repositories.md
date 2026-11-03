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

### SVC-06 — Permissions centralisées avant et après mutation
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1437](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1437)) ; commit `c85104f` ; doc [docs/authentification.md#qui-peut-faire-quoi-](../../docs/authentification.md#qui-peut-faire-quoi-)
- Choix : ResourcePermissions contrôle lecture, mutation avant/après et suppression via AbstractService. Couvrir les enfants et les références modifiées, sans revalidation Bean Validation générale.
- Pourquoi : Empêcher les contournements par changement d’auteur, de parent ou d’image ; partager les règles au lieu de les répéter.
- Code : `ResourcePermissions` (`security`), `AbstractService` (`service.commons`).
- Revenir dessus si : Le texte historique docs/repositories-services.md dit encore « droits à traiter », « sans JWT » et DTO communs ; les contrats API/auth plus récents le remplacent sur ces points.

### SVC-07 — Synchronisation des collections dans un composant métier
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 2157](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L2157)) ; commit `c85104f` ; doc [docs/dto-mappers.md#mapstruct](../../docs/dto-mappers.md#mapstruct) ; 2026-10-23 (session [12-2026-10-23.md, l. 3](/home/h-delaplace/.local/state/cerveau-recette/sessions/12-2026-10-23.md#L3)) (explication du code déjà commité)
- Choix : RecetteContenuUpdater synchronise appartenance, suppressions et créations des enfants ; les mappers restent centrés sur les propriétés scalaires. Partager le traitement des IDs via ElementRecetteDto.
- Pourquoi : Mutualiser la logique des trois types d’élément sans placer leur synchronisation dans chaque mapper.
- Code : `RecetteContenuUpdater` (`service`), `ElementRecetteDto` (`dtos.recette`).

### SVC-08 — Construire le détail DTO dans la transaction
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 2157](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L2157)) ; commit `c85104f` ; doc [docs/api.md#recette-complète-et-tableaux-déléments](../../docs/api.md#recette-complète-et-tableaux-déléments)
- Choix : Assembler les collections du détail recette dans la transaction ; la liste légère et le DTO de modification ne les parcourent pas.
- Pourquoi : Éviter de dépendre d’une session JPA ouverte pendant la sérialisation et de charger les collections pour une liste.

### SVC-09 — Tags globaux créés ou réutilisés, jamais renommés
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1443](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1443)) ; commit `c85104f` ; doc [docs/authentification.md#tags](../../docs/authentification.md#tags) ; doc [docs/audit-api-securite-2026-10-21.md#4-règles-métier-à-décider--pas-des-vulnérabilités-automatiquement](../../docs/audit-api-securite-2026-10-21.md#4-règles-métier-à-décider--pas-des-vulnérabilités-automatiquement)
- Choix : POST réutilise le nom exact (200) ou crée (201) ; conserver casse et espaces significatifs. Retirer PUT/PATCH/DELETE globaux ; un auteur change ses liens de tags. Le catalogue de noms reste public même pour un tag créé pour une recette privée ; seul le lien suit la visibilité de la recette.
- Pourquoi : Un tag partagé ne doit pas être renommé pour toutes les recettes lorsqu’un auteur veut changer le sien.
- Écarté : Renommage ou suppression globale via le CRUD utilisateur — non retenus ; utiliser les liens recette.

### SVC-10 — Purge des tags orphelins différée
- Statut : différé
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1443](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1443)) ; commit `c85104f` ; doc [docs/authentification.md#tags](../../docs/authentification.md#tags)
- Choix : Laisser les tags inutilisés en base ; ne pas ajouter de purge automatique naïve.
- Pourquoi : L’utilisateur l’accepte seulement si elle reste simple et sûre ; la concurrence avec création/réutilisation et nouveaux liens rend ce nettoyage non trivial.

### SVC-11 — Requêtes de contrôle sans flush d’état partiel
- Statut : actif
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1336](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1336)) ; non commité ; doc [docs/erreurs-api.md#références-reçues-et-pannes-techniques](../../docs/erreurs-api.md#références-reçues-et-pannes-techniques)
- Choix : Les vérifications de références et d’ordre utilisent un mode évitant le flush automatique avant les contrôles métier ; exclure l’étape elle-même dans une mise à jour. L’achèvement du lot conflits reste à vérifier.
- Pourquoi : Une requête de contrôle ne doit pas enregistrer une entité partiellement modifiée avant les contrôles d’ordre, de droits et d’appartenance.
- Revenir dessus si : La session 13 déclare la tâche conflits inachevée malgré les contrats annonçant sa validation ; voir ERR-07.

