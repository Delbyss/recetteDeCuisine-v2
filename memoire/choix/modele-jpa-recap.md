# Récapitulatif des entités (ancien `models/LECTURE.md`)

Déplacé du code vers le cerveau le 2026-11-02. Vue d'ensemble des règles posées sur les entités ; les décisions détaillées sont dans [modele-jpa.md](modele-jpa.md). La section « Portée » décrit l'état de `recetteDeCuisineOld`.

## Première version à relire ensemble

Implémentation du 14 octobre 2026. Voir aussi le [schéma métier](../../docs/modele-metier-recettes.md).

## Parcours

`Recette` → `Personne` / `Img` → `Ingredient`, `Etape`, `Ustensile` →
`Tag` / `RecetteTag` → `Avis` / `Consultation`.

`RecetteTag`, `Avis` et `Consultation` sont regroupées dans `models/entities/associations/` (tables seulement dans `entities/`, recette et son contenu dans `entities/recette/`).
Ces trois associations utilisent maintenant les deux FK comme clé primaire,
sans ID Long supplémentaire. Voir [les clés composées](../../docs/cles-composees.md)
pour la forme proposée à relire, le cycle de vie et les limites de vérification.

Enums : `Categorie`, `EtatRecette` (PUBLIC/PRIVE/ARCHIVE), `RoleImage`
(STANDARD/PERSONNELLE) et `TypeImage` (JPEG/PNG). Pas de classe Profil distincte. Mise à jour images du 21 octobre :
[fonctionnement et sécurité](../../docs/images.md).

## Respecté

- `titre` non blanc, de 3 à 150 caractères ; portions non nulles **sans défaut 1 dans l'Entity**.
- Textes d'ingrédients/étapes/ustensiles propres à une recette ; FK indexées.
- Tags globaux uniques ; lien recette/tag unique, sans recréer un catalogue par recette.
- Étoiles de 1 à 5 et un Avis par personne/recette.
- Une Consultation par personne/recette, dernière vue et booléen favori.
  Changer le favori ne modifie pas automatiquement la date de vue.
- Personne/Img : booléen `archive`, initialement faux par défaut Java.
- Recette : `etat` obligatoire sans défaut (PUBLIC/PRIVE/ARCHIVE) remplace `archive`.
  PUBLIC est lisible par tous ; PRIVE/ARCHIVE uniquement par l'auteur, y compris
  pour les éléments de recette. L'auteur est attribué depuis le JWT à la création.
- Images réutilisables, pas de suppression en cascade d'une image partagée.
- Les entités simples héritent de `BaseAbstractPersistable` ; les associations de
  `BaseCompositePersistable`, via un contrat commun `BasePersistable<PK>`.
  `toString` exclut les relations,
   collections, mail, mot de passe et clés internes des fichiers. Seuls les champs
   explicitement sélectionnés sont inclus, ainsi que la version héritée. Égalité PK/hash
  stable : proposition du socle.

## Choix de première version, pas décisions métier définitives

- `Personne` : pseudo, mail et hachage du mot de passe obligatoires ; mail normalisé
  et unique pour la connexion, pseudo non unique servant à l'affichage.
- Catégorie obligatoire, sans défaut. Durées facultatives mais non négatives si
  renseignées ; zéro représente une durée nulle. Portions obligatoires et positives,
  toujours sans initialisation à 1 dans l'Entity.
- Bornes numériques initiales, larges mais finies, choisies avec autorisation :

  | Champ | Plage |
  |---|---|
  | Préparation, cuisson, repos | 0 à 10 080 minutes chacun (7 jours), ou null |
  | Portions | 1 à 1 000 |
  | Ordre d'une étape | 1 à 1 000, unique dans la recette |
  | Étoiles d'un avis | 1 à 5 |

  Les durées permettent les préparations longues sans accepter des millions de
  minutes. Le plafond des portions laisse de la marge pour un groupe ; celui de
   l'ordre des étapes n'impose pas une numérotation continue. Les bornes sont
   déclarées par les contraintes Bean Validation, chacune avec un message explicite.
   Aucun `@Check` Hibernate explicite : ces annotations sont dépréciées depuis Hibernate 7.
   L'application effective des bornes en SQL n'est pas vérifiée ; `@Column(length)`
   fixe la longueur des textes, pas les bornes des nombres.
  Un Integer dépasse de toute façon sa capacité avant d'atteindre une chaîne de
  centaines de chiffres. ID/version techniques ne reçoivent pas ces plafonds métier.
- Chaque texte possède maintenant `@Size(max = ...)` et un `varchar(n)` de même
  longueur. Valeurs initiales choisies avec l'autorisation utilisateur, modifiables :

  | Champ | Maximum |
  |---|---:|
  | Titre de recette | 150 |
  | Description | 5 000 |
  | Conseils | 3 000 |
  | Pseudo | 50 |
  | Adresse mail | 254 |
  | Hachage du mot de passe | 255 |
  | Texte d'ingrédient | 300 |
  | Texte d'étape | 2 000 |
  | Texte d'ustensile | 150 |
  | Nom du tag | 50 |
  | Commentaire d'avis | 2 000 |

  Les limites courtes conviennent aux libellés ; les textes explicatifs conservent
  plusieurs milliers de caractères. La limite de 255 du hachage n'est pas une règle
  sur la longueur du mot de passe saisi. Description/conseils/commentaire restent
   facultatifs. Les enums utilisent `EnumType.STRING` sans longueur explicite.
   Hibernate 7.4 prévoit un `CHECK` sur les valeurs d'un enum stocké en texte ;
   le schéma réellement créé en base n'a pas été vérifié ici.
- Conventions de structure : messages explicites sur chaque contrainte ; bornes
  en constantes `private static final` juste au-dessus du champ, partagées entre
  validation, longueur SQL et message. `@Getter`/`@Setter` de classe conservés.
- Uniquement `@NoArgsConstructor` par entité, puis remplissage par setters.
  Aucun `@RequiredArgsConstructor`, `@AllArgsConstructor` ni constructeur métier.
   Les dates techniques d'images/avis gardent leurs callbacks ; la première publication d'une recette est gérée par le service.
- Textes des enfants et nom du tag non blancs ; étapes positives et ordre unique
  par recette. Aucun minimum d'enfants ni unicité de leurs textes.
- `conseils` est le nom provisoire de l'ancien `noteOuAstuce`.
- ID techniques `Long` générés pour les entités simples. Pour les trois
  associations : `@EmbeddedId CompositeId2Long` et deux `@MapsId` ; la PK du couple
  remplace l'ancien ID généré et rend l'ancienne unicité du couple redondante.
- `Recette.datePublication` est l'unique date de recette : null avant première publication,
  puis fixée définitivement par le service. Après publication le contenu est figé, même
  après passage PRIVE/ARCHIVE ; l'auteur peut changer l'état mais pas le contenu ni l'image.
- `Avis.dateCommentaire` et `Img.dateCreation` sont renseignées à l'insertion ;
  la signification de la date d'un avis modifié reste à préciser.
- `Consultation.dateDerniereVue` nullable pour un favori sans ouverture : ne compter
  comme vues que les lignes où elle est renseignée. Aucun compteur de visites
  répétées, aucun historique de chaque événement.
- Image : propriétaire nul pour STANDARD système, obligatoire pour PERSONNELLE.
  `publicAccessible` est calculé depuis le rôle et les références profil/recette.
  Clé de fichier locale interne et métadonnées de format/dimensions gérées
  côté serveur ; vrai PNG STANDARD généré au premier besoin. Les uploads sont
  des JPEG/PNG décodés et réencodés, avec limites et droits sur la lecture des octets.
- Les collections `mappedBy` n'ajoutent pas de FK inverse. Il faut renseigner le
  côté propriétaire (enfant/lien) pour enregistrer une relation.
- Recette : ALL/orphanRemoval sur les trois collections de contenu ; REMOVE sur les
  liens tags/avis/consultations, uniquement lors de la suppression physique d'une recette
  jamais publiée. Après publication, DELETE archive sans supprimer ces liens. Aucune
  cascade vers comptes, images ou tags globaux. Les autres politiques de suppression restent à arbitrer.

## Portée

Entités, blocs génériques et désormais dix repositories/services CRUD concrets :
voir [la couche CRUD](../../docs/repositories-services.md).
Dix Request, dix Response et dix mappers MapStruct sont disponibles, avec injection de validation :
voir [DTO/mappers](../../docs/dto-mappers.md).
Dix contrôleurs CRUD techniques sont disponibles : voir [API](../../docs/api.md).
Pas de compte de démo. Inscription, JWT d'accès + refresh avec rotation et droits
de propriété sont implémentés, également en profil `dev` :
[authentification](../../docs/authentification.md).
Tests MVC, transactions H2 et fichiers temporaires isolés ; aucun lancement de
PostgreSQL réel (le `create-drop` existant peut effacer des tables).
