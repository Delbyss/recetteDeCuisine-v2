# DTO par ressource et contrat d’opération

Chaque ressource possède son dossier sous `dtos/` : `avis`, `consultation`,
`etape`, `img`, `ingredient`, `personne`, `recette`, `recettetag`, `tag`, `ustensile`.
Les dix mappers sont dans `api/mappers/` (à côté de `api/dtos/`), rangés comme les autres couches : `recette/`, `associations/`, Personne et Img à la racine, génériques dans `commons/`.

Exemple :

```text
dtos/recette/
    RecetteResumeDto.java       réponse de la liste, sans collections
    RecetteLectureDto.java      détail et réponses des écritures, collections incluses
    RecetteEcritureDto.java     corps des POST et PUT
    RecetteModificationDto.java corps des PATCH
```

Les trois contrats sont indépendants et déclarent directement leurs attributs :
aucun parent `CommunDto`, aucun getter redéfini pour porter une obligation.
Les déclarations de champs sont répétées volontairement pour rester visibles dans
l’IDE et permettre à chaque contrat d’évoluer sans imposer ses champs aux autres.
Les entités restent la source de vérité des contraintes métier de base.

Les trois DTO utilisent `@CopieContraintes(Entite.class)` : contraintes de valeur
et obligations sont copiées automatiquement, sans transformation, depuis l’entité.
La lecture ne sert jamais d’entrée aux mappers.
`ModificationDto` utilise `@GlobalSchema(requiredMode = Schema.RequiredMode.NOT_REQUIRED)` :
ses propriétés sont omissibles dans le schéma, sans changer les valeurs acceptant null.
Un `@Schema(requiredMode = REQUIRED ou NOT_REQUIRED)` local garde la priorité.

Les exceptions sont locales : une annotation explicite remplace la même famille
copiée, `@CopieContraintes.Exclude` exclut toute copie sur un membre, et
`@CopieContraintes.Include(except = {...})` filtre certaines familles. Les IDs des relations
utilisent `@CopieContraintes.Include(sourceField = "recette", only = {NotNull.class})`
(avec le champ source approprié) : l'obligation vient de l'entité, `@Positive` reste local.
L'image d'inscription conserve son exception explicite `except = {NotNull.class}`.
Le mode de classe `onlyExplicitlyIncluded = true` permet de ne copier que les membres inclus.
`LectureDto` déclare
aussi les dates et l’archivage gérés par le serveur.

`DtoBase` mutualise ID Long et version ; `DtoVersionnage` porte seulement la
version des trois associations à clé composée. Ces propriétés restent en lecture
seule JSON. Les associations exposent leurs deux FK, sans ID artificiel.

Les contrôleurs utilisent `@Valid` pour POST/PUT, sans groupes CRUD.
POST et PUT partagent leur type d’écriture ; PUT efface les facultatifs omis.
PATCH reçoit le JSON brut et `PatchSupport` valide uniquement ses propriétés
 présentes et désérialisables avant le service. La validation porte sur le payload
 partiel avec cascade `@Valid`, puis filtre les violations selon les propriétés
 présentes ; elle ne revalide jamais l'entité ou le DTO final assemblé.
Les noms JSON et alias sont rattachés au nom Java de la contrainte ; les champs
en lecture seule ne sont ni validés ni appliqués. Les inconnus suivent la
configuration Jackson (actuellement ignorés). Cette présence n'est pas une
responsabilité du copieur ni de `GlobalSchema`. Les versions restent gérées par le
serveur : elles ne sont pas encore des jetons de concurrence fournis par le client.

Recette n'expose plus `dateCreation`/`dateModification` : `datePublication` est la date
de première publication, en lecture seule dans `RecetteLectureDto` et `RecetteResumeDto`,
absente des entrées. Le gel du contenu après cette date est un contrôle de service,
pas une revalidation générale du PATCH. Voir [la politique de publication](api.md#première-publication-contenu-figé-et-suppression).

`PersonneInscriptionDto` déclare ses propres champs et étend seulement `DtoBase` :
mot de passe brut en écriture seule, obligatoire ; `imgId` facultatif (sans choix, pas d'image). Les autres contrats Personne ne possèdent pas de mot
de passe. `PersonneLectureDto` est public et ne contient pas le mail ; le contrat
privé `PersonneCompteDto` le contient, via `PersonneMapper.toCompteDto`.
Le hachage n’est jamais exposé.
`ImgEcritureDto` contrôle aussi la présence du propriétaire d’une image personnelle.
Le rôle est désormais `RoleImage` (`STANDARD`/`PERSONNELLE`), pas une visibilité
librement choisie. `publicAccessible`, format et dimensions sont des
sorties gérées par le serveur, absentes des contrats modifiables. La clé interne
de fichier n'est pas exposée. Voir [les images](images.md).

## MapStruct

`toDto` et `toModificationDto` copient les champs simples et les IDs des relations.
Exception explicite pour Recette : `toDto` parcourt les trois collections dans la
transaction du service ; `toResumeDto` et `toModificationDto` ne les parcourent pas.
Les DTO imbriqués déclarent ID/texte et ordre pour les étapes, sans `recetteId`.
La synchronisation des collections appartient à `RecetteContenuUpdater`, pas au
mapper : conserver les IDs, vérifier l'appartenance, supprimer les absents et
créer les nouveaux. Le mapping scalaire reste une liste blanche séparée.
Voir [le contrat des tableaux](api.md#recette-complète-et-tableaux-déléments).
Les mappings de relations de sortie sont
mutualisés par `@RelationsSortie` dans chaque mapper concerné.
`EntityReferenceMapper` lit l'identifiant d'un proxy sans l'initialiser.
Pour les associations, les deux IDs de sortie proviennent de la clé composée.

`toEntity` est un **assemblage initial** :

- whitelist explicite des propriétés via `@BeanMapping(ignoreByDefault = true)` ;
- pas de recopie des ID générés, version, archive, dates ou collections ;
- PK composée reconstruite avec les deux FK et références correspondantes ;
- aucun changement d'identité d'une association existante ;
- pas de hachage inventé : Personne issue du mapper est incomplète pour une
  insertion avant que `InscriptionService` n’ait établi le hachage BCrypt.

`EntityDtoMapper<E, W, P, L>` distingue l’entité, l’écriture, la modification
partielle et la lecture. `toEntity`/`replace` acceptent uniquement l’écriture ;
`patch` accepte uniquement la modification assemblée, et la lecture n’est pas une entrée.
Personne possède aussi une surcharge explicite `toEntity(PersonneInscriptionDto, ...)`.
Une annotation MapStruct locale `@ChampsEditables` mutualise la liste blanche
des mappings sans imposer d’héritage aux DTO. Les mappings d’identité des
associations restent réservés à la création ; RecetteTag n’a aucun champ modifiable.

Les mappers sont des beans Spring avec injection par constructeur. Les références
sont résolues via le paramètre `@Context EntityReferences`. L'implémentation
`JpaEntityReferences` vérifie chaque ID fourni avec un `select 1` avant
`EntityManager.getReference` ; appeler depuis une transaction. Une référence absente
produit une 404 explicite. Ce contrôle ajoute une requête par référence, sans charger
ses propriétés, et ne vérifie ni les droits ni les suppressions concurrentes.
Voir [les erreurs de l’API](erreurs-api.md).

`replace` et `patch` utilisent `@MappingTarget` sur l'instance existante et copient
les nulls éditables (`SET_TO_NULL` en PATCH). Après contrôle préliminaire,
`updateWith` charge une seule fois l'entité ; `toModificationDto` initialise le
DTO, puis Jackson `readerForUpdating` applique le JSON. Les valeurs absentes
restent donc initialisées et les nulls explicites sont conservés.
Les trois associations conservent toujours leurs PK/références d'identité.
Leurs composantes fournies sont comparées au chemin avant chargement : null ou
différence produit une 400. Le contrôleur Consultation refuse `favori:null`,
non représentable par le booléen primitif de l'entité, sans refuser `false`.

Les mappers n'appellent pas eux-mêmes le Validator : les contrôleurs valident les
entrées complètes avec `@Valid` et les seules propriétés présentes en PATCH.
Aucune validation complète finale, cascade ou contrainte de classe n'est ajoutée
au traitement générique ; les contrôles avancés restent aux contrôleurs.
Les services appliquent séparément les autorisations de `ResourcePermissions`
dans la transaction, avant et après mutation : ce n'est pas une seconde validation
Bean Validation de l'état final. Les listes de consultations et d'images sont
filtrées en requête, avant pagination, pour ne pas exposer de totaux privés.
Les routes PUT/PATCH/DELETE globales de Tag sont supprimées : un nom exact est
créé ou réutilisé, et l'auteur modifie les liens de sa recette.
Voir [les routes et limites](api.md).

## Vérification

Tests hors base : génération effective des dix mappers, mappings scalaires,
proxies Hibernate détachés non initialisés pour les relations, deux composantes
des trois associations, dates rejetées en entrée JSON mais présentes en sortie,
absence de hachage, validation réelle des annotations générées et schéma Swagger.
Pas de test d'insertion/flush ni de requêtes réelles sur PostgreSQL.
Les tests couvrent les dix contrats complets et partiels, ainsi que les schémas
OpenAPI distincts sans stratégie `ALWAYS` ni schéma PATCH fabriqué globalement.
Ils contrôlent aussi que chaque contrat déclare ses propres champs et n’hérite
que de la base technique, ainsi que la conservation des absents et la recopie
des nulls explicites autorisés en PATCH, comme des nulls facultatifs en PUT.

Sources générées consultables après build sous `target/generated-sources/annotations`.
Ne pas modifier ces fichiers : modifier les interfaces de mapper.

Copie, redéfinitions et rapport : [copie des attributs](copie-contraintes.md).
