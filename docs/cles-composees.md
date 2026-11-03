# Associations à clé composée — forme à relire

Implémentation du 14 octobre 2026 à la demande utilisateur. Aucun changement
appliqué à une base existante ; le catalogue `java-socle/code` n'est pas synchronisé
avec cette proposition avant relecture.

## Structure

- `BasePersistable<PK>` : contrat commun ID/version et détection Spring Data `isNew`.
- `BaseAbstractPersistable<PK>` : branche existante, ID généré par Spring Data JPA.
- `BaseCompositePersistable<PK extends CompositeIdentifier>` : branche sans ID
  généré, version et identité partagées ; l'entité déclare son `@EmbeddedId`.
- `CompositeIdentifier` : contrat d'une clé complète, sans imposer son nombre de
  composantes. Aucune clé à trois composantes implémentée.
- `CompositeId2Long` : unique classe `@Embeddable` réutilisée ici, `cle1`/`cle2`
  de type Long, égalité/hash par valeur. Pas de paramètres de type JPA opaques :
  les deux types SQL sont concrets ; la généricité est dans les contrats Java.
- `BaseRepository<T, PK>` et `AbstractService<T, PK, R>` ne figent plus PK à Long.
  `Service<T, ID>` était déjà générique. Aucun service/repository métier ajouté.

## Correspondances

| Entité | cle1 / FK | cle2 / FK | Clé primaire SQL |
|---|---|---|---|
| RecetteTag | recette / recette_id | tag / tag_id | (recette_id, tag_id) |
| Avis | personne / personne_id | recette / recette_id | (personne_id, recette_id) |
| Consultation | personne / personne_id | recette / recette_id | (personne_id, recette_id) |

`@EmbeddedId` désigne l'objet clé ; `@MapsId("cle1")` et `@MapsId("cle2")`
associent ses composantes aux relations. `@JoinColumn` fournit les noms des
colonnes réelles. Pas de `@AttributeOverride` sur ces composantes dérivées : le
mapping provient de la relation. Pas de colonne ID supplémentaire et plus de
contrainte unique du couple, déjà garantie par la PK.

## Création et lecture

Uniquement `@NoArgsConstructor`, puis setters :

```java
RecetteTag lien = new RecetteTag();
lien.setRecette(recette);
lien.setTag(tag);
// Sauvegarde dans une transaction ; références gérées ou obtenues par getReference.
// Le repository est typé BaseRepository<RecetteTag, CompositeId2Long>.
```

L'objet ID vide est initialisé dans l'entité. À la persistance, `@MapsId` reporte
les identifiants des parents dans ses composantes ; les deux références doivent
être renseignées et les parents avoir une identité au moment requis. Les relations
n'ont pas de cascade PERSIST : persister les parents avant l'association.
Les setters ne synchronisent pas immédiatement les composantes de l'ID en mémoire.

Pour rechercher un lien, construire `CompositeId2Long` avec ses deux setters,
puis passer cet objet à `findById`. L'ordre cle1/cle2 dépend du tableau ci-dessus.
Limite du type partagé : le compilateur ne distingue pas une clé Avis d'une clé
RecetteTag ; des classes de clé métier dédiées offriraient un typage plus strict.

Une fois persistée, **ne pas modifier la clé ni remplacer un membre du couple** :
supprimer l'ancien lien puis créer le nouveau. Les setters existent pour JPA et
l'assemblage initial, pas comme autorisation de mutation de l'identité.

## Identité et version

Une nouvelle association peut déjà avoir une clé attribuée : `isNew()` utilise
la version nullable, pas `id != null`. Ne pas renseigner une version à la création.
Une entité sans clé complète n'est égale qu'à elle-même. Ensuite : même type et
même clé ; hash stable par type. La clé elle-même compare ses deux valeurs.
`toString` de la base expose ID/version, sans parcourir les relations.

## Vérification et limites

`CompositeAssociationMappingTest` initialise Hibernate 7.4.5 avec dialecte
PostgreSQL, accès aux métadonnées JDBC désactivé, fournisseur sans connexion
et génération de schéma désactivée. Il vérifie les trois PK/FK, l'absence d'ID
technique et de colonnes cle1/cle2, ainsi que l'égalité et la détection de création.
Deux tests réussis. Aucun contexte Spring ni démarrage application/BDD.

Ce n'est **pas** un test d'insertion/lecture réelle : le report des ID au flush,
les requêtes repository et les conflits concurrents restent à tester en base de
test dédiée. Ne pas lancer l'application actuelle pour vérifier sans accord :
sa configuration `create-drop` peut recréer les tables. Une base à conserver
nécessiterait une migration explicite avant ce changement de PK.

Référence : [Jakarta Persistence — MapsId](https://jakarta.ee/specifications/persistence/3.2/apidocs/jakarta.persistence/jakarta/persistence/MapsId.html).
