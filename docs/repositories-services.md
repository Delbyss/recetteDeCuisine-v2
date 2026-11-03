# Repositories et services — CRUD de base

Implémentation du 14 octobre 2026, niveau Standard. Les [DTO/mappers](dto-mappers.md)
ont été ajoutés ensuite, sans remplacer le contrat CRUD en entités. Les
[contrôleurs techniques](api.md) sont maintenant disponibles.

## Rangement

Pour chacune des dix entités :

- `repositories/<Entite>Repository` étend `BaseRepository<Entite, PK>` ;
- `service/<Entite>Service` étend le contrat CRUD `Service<Entite, PK>` ;
- `service/impl/<Entite>ServiceImpl` étend `AbstractService<Entite, PK, Repository>`
  et implémente l'interface métier, avec `@Service` et injection par constructeur.

Pas de méthodes métier inventées ni de requêtes personnalisées pour l'instant.
Les interfaces repository sont détectées par Spring Data sans ajouter `@Repository`.

| Entités | PK |
|---|---|
| Personne, Recette, Img, Ingredient, Etape, Ustensile, Tag | Long |
| RecetteTag, Avis, Consultation | CompositeId2Long |

Le CRUD commun reste générique en PK. Les recherches, modifications et suppressions
refusent un ID absent ou une clé composée incomplète avant d'appeler le repository.
La création accepte l'ID composé initialement vide : `@MapsId` le complète lors
de la persistance à partir des relations renseignées.

## Transactions et validation

- Lecture : transactions `readOnly = true` héritées du service abstrait.
- Écriture : transactions héritées pour `create`, `update`, `delete`, `deleteById`.
- Appels via les beans Spring requis pour appliquer ces transactions.
- `createWith(Supplier)` et `updateWith(ID, Consumer)` permettent l'assemblage et
  la modification de l'instance chargée dans la transaction, sans nouvelle règle métier.
- Pas de `@Valid` sur `create`/`update` du contrat d'entités : certaines propriétés
  techniques obligatoires (dates) sont renseignées par `@PrePersist` seulement.
  Une validation de méthode anticipée les rejetterait avant le callback.
- Les contraintes des entités restent en place pour la validation automatique JPA,
  normalement effectuée après les callbacks, avant les écritures SQL. Le test hors
  base ne prouve pas ce cycle d'insertion réel. Les futurs DTO permettront une
  validation dédiée des données d'entrée, distincte de l'état persistant complet.
- `Optional.empty` pour une recherche facultative ; `NotFoundException` pour une
  ressource requise absente. Pas de catch global convertissant une panne en absence.

## Limites volontaires

Ce sont des services techniques CRUD, pas encore des workflows métier complets :

- `delete` est une **suppression physique**, pas un archivage. Ne pas l'exposer
  directement pour Personne/Recette/Img sans définir la politique métier.
- `create` délègue à `save` ; il ne garantit pas à lui seul un refus de toute
  tentative de mise à jour. Le choix persist/merge est celui de Spring Data.
- `update` vérifie l'existence puis sauvegarde ; ce contrôle ne remplace ni la
  version optimiste ni la gestion des courses concurrentes.
- Droits, filtrage des archives, normalisation, gestion des favoris/vues, mise à
  jour globale des recettes et assemblage des relations seront traités séparément.
- Les endpoints CRUD techniques existent maintenant via DTO communs aux entrées/sorties,
  sans JWT. Le POST Personne passe par `InscriptionService` pour le hachage BCrypt.

## Vérification

`mvn -B test` dans `back/recetteCuisine` : **15 tests réussis** (2 de mapping,
13 de CRUD). Les dix contrats entity/PK et leur délégation CRUD sont vérifiés.
Le test de mapping initialise aussi les dix vrais proxies Spring Data via
`JpaRepositoryFactory` et vérifie les types d'ID du modèle Hibernate, sans requête.
Particularité observée avec l'ID générique hérité de `AbstractPersistable` :
`JpaEntityInformation.getIdType()` annonce `Serializable` pour Recette, alors que
le mapping d'identifiant Hibernate est bien `Long` et les contrats repository/service
sont typés Long. Les assertions vérifient donc le mapping Hibernate pour les sept
ID simples et les métadonnées Spring Data pour les clés composées concrètes.
Cette différence de métadonnées ne constitue pas un test de requête réelle.
Un contexte Spring restreint vérifie l'injection des dix services et les transactions
héritées avec repositories et gestionnaire de transactions simulés, sans Boot/JDBC.

Restent à vérifier sur une base dédiée : comportement réel des repositories,
insertion/flush `@MapsId`, callbacks/validation et concurrence. Ne pas démarrer
l'application actuelle sans accord (`create-drop`).

## Erreurs métier et techniques

Un identifiant absent/incomplet produit `BadRequestException` (400), une ressource
requise absente `NotFoundException` (404). Les exceptions métier portent des messages
publics ; `ServiceException` et les erreurs techniques restent des 500 masquées.
Le résolveur de références contrôle les ID reçus avant de créer les proxys dans
la transaction. Voir [le contrat complet des erreurs](erreurs-api.md).
