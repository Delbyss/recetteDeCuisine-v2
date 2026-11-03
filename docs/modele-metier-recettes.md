a o# Modèle métier — recettes

Restitution du besoin du 13 octobre 2026, avec une **première version des entités
à relire**, créée le 14 octobre 2026.
Les règles non précisées sont signalées comme décisions à prendre.

Code et choix provisoires de cette première version :
[guide de lecture des entités](../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/models/LECTURE.md).
Les champs inconnus ne sont pas inventés. Les règles d'images ont été précisées
et leur stockage local implémenté le 21 octobre : [images](images.md).

## 1. Schéma et cardinalités

```mermaid
erDiagram
    PERSONNE ||--o{ RECETTE : "crée"
    RECETTE ||--o{ INGREDIENT : "contient"
    RECETTE ||--o{ ETAPE : "contient"
    RECETTE ||--o{ USTENSILE : "nécessite"
    RECETTE ||--o{ RECETTE_TAG : "possède"
    TAG ||--o{ RECETTE_TAG : "classe"
    PERSONNE ||--o{ AVIS : "rédige"
    RECETTE ||--o{ AVIS : "reçoit"
    PERSONNE ||--o{ CONSULTATION : "consulte / garde en favori"
    RECETTE ||--o{ CONSULTATION : "est consultée / gardée en favori"
    IMG ||--o{ PERSONNE : "illustre le profil"
    IMG ||--o{ RECETTE : "illustre"
    PERSONNE o|--o{ IMG : "possède (proposition hors compte 0)"
```

Lecture : `||` = exactement un ; `o|` = zéro ou un ; `o{` = zéro à plusieurs.
Chaque personne et chaque recette a une image. Une image peut être réutilisée.
Le propriétaire est nul pour les images STANDARD système, obligatoire pour les
images PERSONNELLE ; leur accès public est dérivé de l'utilisation.

- Une recette a **un auteur** ; une personne peut créer plusieurs recettes.
- Une recette contient plusieurs ingrédients, étapes et ustensiles propres à elle.
  Leur minimum obligatoire n'est pas encore défini : le schéma autorise zéro.
- Recettes et tags sont en **plusieurs-à-plusieurs**, via `RECETTE_TAG`.
- Avis et consultations relient une personne à une recette. Le statut favori
  fait partie de la consultation dans cette proposition simplifiée.
- `Categorie` est une **enum**, pas une table dans cette proposition.
- « Profil » est ici la présentation d'une personne, **pas une entité distincte
  confirmée**. Une table `Profil` n'est pas ajoutée sans besoin supplémentaire.

## 2. Entités et champs

Implémentation actuelle : ID `Long` généré pour les entités simples ; deux FK
comme clé primaire pour `RecetteTag`, `Avis` et `Consultation`. La forme commune
est proposée pour relecture dans [les clés composées](cles-composees.md).
« Non précisé » signifie que le besoin ne fixe pas encore la règle.

### Recette — entité principale

| Champ | Type proposé | Règle |
|---|---|---|
| `id` | Identifiant | Clé primaire |
| `auteur` | Personne | Obligatoire, un auteur par recette |
| `img` | Img, nullable | Au plus une image par recette (`null` = aucune) ; personnelle ou disponible pour tous |
| `titre` | Texte | Obligatoire ; proposition : non blanc |
| `description` | Texte | Caractère obligatoire non précisé |
| `categorie` | Enum Categorie | `APERITIF`, `ENTREE`, `PLAT`, `DESSERT`, `SOUPE`, `ACCOMPAGNEMENT`, `PETIT_DEJ_BRUNCH`, `BOISSON` ; obligatoire |
| `preparationMinutes` | Entier | Facultatif, ≥ 0 si renseigné dans la version actuelle |
| `cuissonMinutes` | Entier | Idem |
| `reposMinutes` | Entier | Idem |
| `portions` | Entier | **NOT NULL**, valeur par défaut **1 dans l'assemblage**, pas dans l'Entity |
| `conseils` | Texte | Nouveau nom proposé pour les notes/astuces ; distinct des étoiles de l'avis |
| `datePublication` | Date/heure nullable | Première publication, fixée par le serveur, jamais effacée ni actualisée |
| `etat` | Enum EtatRecette | PUBLIC / PRIVE / ARCHIVE ; obligatoire, sans valeur par défaut |

Collections liées : `ingredients`, `etapes`, `ustensiles`, `tags`.
Règle confirmée le 23/10/2026 : tant que `datePublication` est nulle, le contenu est
modifiable et le DELETE est physique (avec ses dépendances). Après première publication,
tout le contenu, image comprise, est figé ; seuls l'état et les activités des lecteurs
évoluent. DELETE archive alors la recette, sans casser les favoris/avis. Une nouvelle
variante nécessite une nouvelle recette ; aucune copie automatisée par le backend.
La version actuelle impose des portions ≥ 1 et des durées ≥ 0 si renseignées.
Ces bornes raisonnables ont été choisies avec l'autorisation utilisateur du 14 octobre,
qui pourra les ajuster. Les maxima des String sont détaillés dans le guide de lecture.

### Personne / Utilisateur

Un seul concept dans cette restitution ; nom Java final à choisir.

| Champ | Type proposé | Règle |
|---|---|---|
| `id` | Identifiant | Clé primaire |
| `pseudo` | Texte | Obligatoire/unicité/casse à préciser |
| `adresseMail` | Texte | Obligatoire/unicité/casse à préciser |
| `motDePasse` | Texte | À stocker sous forme de **hachage**, jamais en clair |
| `img` | Img, nullable | Au plus une image de profil (`null` = aucune) ; personnelle ou disponible pour tous |
| `archive` | Booléen | Soft delete ; état initial demandé : `false` |

Pas de dates supplémentaires inventées pour cette entité.

### Ingredient, Etape et Ustensile

**Choix proposé : trois tables d'enfants**, plutôt qu'un catalogue global.
Chaque ligne appartient à une recette ; deux recettes peuvent répéter le même
texte sans être liées au même objet.

| Entité | Champs proposés | Règles |
|---|---|---|
| Ingredient | `id`, `recette`, `texte` | Pas d'unicité globale sur le texte |
| Etape | `id`, `recette`, `texte`, `ordre` | `ordre` proposé pour conserver la séquence |
| Ustensile | `id`, `recette`, `texte` | Pas d'unicité globale sur le texte |

Pour les étapes, proposer une unicité `(recette, ordre)` ; numérotation à partir
de 1 et obligation du texte restent à valider. Pour ingrédients/ustensiles,
l'ordre d'affichage et l'autorisation de doublons **dans une même recette** restent
à décider. Aucun champ quantité/unité n'est ajouté : le besoin parle de texte libre.

Alternative possible : collections JPA de chaînes (`@ElementCollection`), également
stockées dans des tables. Le choix définitif n'est pas encore arrêté.

**Stockage et indexation :** garder une seule clé étrangère `recette_id` dans chaque
table enfant. Ajouter un index sur `Ingredient.recette_id` et `Ustensile.recette_id` ;
un index unique `(recette_id, ordre)` peut servir à la fois à la recherche des étapes
et à leur unicité. PostgreSQL n'indexe pas automatiquement la colonne référençante
d'une clé étrangère. Ces index seront à déclarer dans JPA/migrations si ce modèle
de tables enfants est retenu.

Une liste `Recette.ingredients` avec `@OneToMany(mappedBy="recette")` est seulement
le côté inverse de la même relation : elle **n'ajoute ni deuxième FK ni liste d'IDs
stockée dans Recette**. Elle facilite la navigation Java, pas automatiquement les
performances. Le chargement (`LAZY`, requêtes dédiées/fetch) et les index comptent
plus ; éviter de charger toutes les collections pour une simple liste de recettes.
La FK évite aussi les enfants orphelins lors d'une suppression physique ; cascade
ou suppression explicite seront à décider, sans les confondre avec l'archivage.

### Tag et RecetteTag

| Entité | Champs proposés | Règles |
|---|---|---|
| Tag | `id`, `nom` | Nom **unique globalement** |
| RecetteTag | `recette`, `tag` | Couple unique / clé composée proposée |

Un tag existant est réutilisé par son identifiant, pas recréé. Définir la
normalisation (`Cuisine` = `cuisine` ? espaces ?) avant de fixer l'unicité SQL.
Deux créations simultanées doivent rester protégées par la contrainte en base.

### Avis — étoiles et commentaire

| Champ | Type proposé | Règle |
|---|---|---|
| `personne` | Personne | Auteur de l'avis |
| `recette` | Recette | Recette notée |
| `etoiles` | Entier | De **1 à 5** inclus |
| `commentaire` | Texte | Un seul commentaire par personne et recette ; obligatoire ou non à confirmer |
| `dateCommentaire` | Date/heure | Date associée au commentaire ; sens en cas d'édition à décider |

**Interprétation proposée : un seul Avis par couple `(personne, recette)`**, donc
unicité de ce couple et commentaire dans la même ligne. Cela suppose aussi une
seule note par personne/recette ; à confirmer si le besoin permet plusieurs notes.
Pas de seconde date ajoutée.

### Consultation — historique utilisateur et statut favori

Correction du besoin : ne pas traiter le favori comme une entité indépendante par
défaut. La liaison personne–recette mémorise les recettes vues et peut porter en
plus le booléen favori. Nom proposé : **`Consultation`**.

| Champ | Type proposé | Règle |
|---|---|---|
| `personne` | Personne | Lecteur |
| `recette` | Recette | Recette consultée |
| `dateDerniereVue` | Date/heure | Mise à jour lors de chaque nouvelle consultation |
| `favori` | Booléen | Indique si la personne conserve cette recette en favori |

Choix proposé : une ligne unique par `(personne, recette)`, une seule date,
index unique du couple et index `(personne_id, dateDerniereVue)` pour l'historique.
Prévoir un index commençant par `recette_id` pour les comptages par recette ;
l'index `(personne_id, recette_id)` ne le remplace pas à lui seul.

- Historique utilisateur : recettes déjà consultées, triées par dernière vue.
- Vues uniques d'une recette : nombre de lignes de consultation de cette recette.
- Favoris : filtrer `favori=true` ; changer le favori **ne met pas à jour** la date
  de dernière vue et ne compte pas automatiquement une nouvelle consultation.
- Visites totales répétées : cette table seule ne les compte pas. Si ce nombre
  est souhaité, proposer `nombreVues` dans la liaison, incrémenté atomiquement à
  chaque visite (somme par recette), ou des événements de visite séparés si l'on
  veut un historique détaillé. **Ce choix reste à valider.**
- Les visites anonymes et ce qui déclenche réellement une vue restent à définir.

Pas de `dateFavori` séparée dans ce modèle. Un favori posé depuis une liste sans
ouvrir la recette impose un choix : autoriser `dateDerniereVue=null` (en excluant
ces lignes de l'historique/comptage des vues) ou séparer Favori et Consultation.
Ne pas enregistrer une fausse vue pour résoudre ce cas. Le besoin actuel ne
justifie pas une seconde table si les favoris portent sur des recettes déjà vues.

### Img

Précision utilisateur : une image sert au profil d'une personne **ou** à une recette.
Chaque personne et chaque recette a une image ; certaines images sont disponibles
pour tous. Une image personnelle appartient à une personne.

L'idée d'un propriétaire `Personne.id = 0` représenterait le catalogue public.
Elle est réalisable avec un compte technique réservé, mais **déconseillée** ici :
un identifiant magique mêle utilisateur authentifiable et notion de partage ; il
faut également gérer explicitement le compte fictif, son archivage et ses droits.

**Règles validées et implémentées le 21 octobre 2026 :**

| Champ | Type | Règle |
|---|---|---|
| `id` | Identifiant | Clé primaire |
| `proprietaire` | Personne, nullable | Personne ayant ajouté l'image ; `null` pour une image système |
| `role` | Enum RoleImage | `STANDARD` système ou `PERSONNELLE` |
| `publicAccessible` | Booléen calculé | STANDARD toujours public ; PERSONNELLE public si un profil/une recette PUBLIC l'utilise |
| `type` | Enum TypeImage | `JPEG` ou `PNG`, constaté et réencodé côté serveur |
| `cleFichier` | Clé interne | UUID + extension ; chemin interne non exposé aux clients |
| `dateCreation` | Date/heure | Une seule date demandée pour l'image ; sens « création/ajout » proposé |
| `archive` | Booléen | Soft delete demandé pour Img, état initial `false` comme les autres entités archivables |

- STANDARD : propriétaire nul, toujours accessible ; images système protégées des écritures utilisateur.
- PERSONNELLE : propriétaire obligatoire ; simple stockage privé, accès public
  si utilisée par un profil ou une recette PUBLIC. Retirer le dernier lien public rend à nouveau l'image privée.
- Le booléen d'accès est calculé par SQL, pas modifiable par le client. Même règle
  pour le fichier et les métadonnées ; seuls son propriétaire et ses ressources
  peuvent utiliser une image personnelle, même lorsqu'elle est publiquement lisible.
- Première inscription : une vraie image STANDARD PNG est générée au besoin,
  sans compte technique 0 ni fichier utilisateur arbitraire choisi comme défaut.
- Upload local JPEG/PNG : vérification des octets, décodage/réencodage, limites de
  taille/dimensions. SVG/GIF exclus. Détails et limites : [images](images.md).
- Pas de suppression en cascade depuis les profils/recettes. Supprimer une image
  utilisée donne 409 ; retirer ses références avant de la supprimer. Nettoyage du
  fichier après commit, compensation des nouveaux fichiers en cas de rollback.

## 3. Soft delete

`Personne.archive`, `Recette.etat=ARCHIVE` et `Img.archive` permettent l'archivage sans suppression
physique. L'état initial doit être `false` ; endroit où l'initialiser à choisir.

Les effets restent à définir : visibilité d'une recette archivée, possibilité de
la noter, traitement des recettes d'une personne archivée, réactivation d'un
compte, conservation des avis/consultations (favoris inclus) et filtrage des requêtes.
**Aucune cascade de suppression physique n'est déduite du soft delete.**

Pour une image archivée : définir si les profils/recettes qui l'utilisent continuent
de l'afficher ou basculent sur l'image par défaut. Proposition : interdire sa sélection
pour de nouveaux usages ; conserver le fichier tant que les références existantes
en ont besoin. Ces effets ne sont pas encore validés.

## 4. Points à valider avant de coder

1. Compléter éventuellement le catalogue STANDARD et l'interface de sélection ;
   modèle, stockage local, image initiale et droits de base sont désormais implémentés.
2. Champs obligatoires, longueurs et normalisation du pseudo/mail/tag.
3. Revoir si nécessaire les limites initiales : catégorie obligatoire, durées
   facultatives non négatives, portions positives et maxima des textes.
4. Minimum d'ingrédients/étapes/ustensiles, ordre et doublons dans une recette.
5. Un seul avis/note par personne/recette ? Commentaire obligatoire ? Édition ?
6. Vues uniques ou visites totales ? Favori sans consultation ? Valeur initiale de
   `favori` et date initiale de modification d'une recette.
7. Politique de visibilité et d'accès après archivage.

Ces choix métier devront être stabilisés avant de définir leurs annotations.
Voir [la copie des annotations DTO](copie-contraintes.md).
