# Images : rôles, fichiers et accès

Règles confirmées les 21, 22 et 23 octobre 2026. `RoleImage` remplace `VisibiliteImage` et le
champ JSON `role` remplace `visibilite`. `TypeImage` désigne le format du fichier,
pas sa visibilité : seulement `JPEG` et `PNG` dans ce TP.

## Accès automatique

| Rôle | Propriétaire | `publicAccessible` |
|---|---|---|
| `STANDARD` | Aucun, image système | Toujours `true` |
| `PERSONNELLE` | Compte ayant envoyé le fichier | `true` si référencée par un profil ou une recette PUBLIC ; sinon `false` |

Le propriétaire garde accès à ses images personnelles non utilisées. La liste et
son total sont filtrés avant pagination. Une image personnelle affichée dans un
profil/une recette PUBLIC est lisible par tous, mais seul son propriétaire peut la
modifier ou l'affecter à ses propres ressources. Une inscription anonyme ne peut
choisir qu'une image STANDARD existante.

Une image personnelle non publique est masquée par une **404 identique à un ID absent**
pour les anonymes et les autres comptes, sur les métadonnées comme sur le fichier.
Un autre compte peut lire une image publique, mais sa modification, suppression ou
réaffectation à ses propres ressources reste interdite (**403**). Les écritures anonymes
restent **401** au niveau de l'authentification. La sélection d'une image privée d'autrui
par ID est également refusée en 404.

`publicAccessible` est en lecture seule, calculé par Hibernate `@Formula` avec
les références `Personne.img`/`Recette.img`. Ce n'est pas un booléen enregistré à
mettre à jour manuellement. Les mêmes conditions servent au filtrage SQL du
repository et au contrôle des octets. Le retrait du dernier lien rend l'image
privée au prochain chargement, sans tâche de synchronisation ni compteur fragile.
Une recette PRIVE ou ARCHIVE ne rend pas son image publique. Un lien de profil
compte toujours comme une utilisation publique, même si le compte est archivé.
Les références privées continuent de bloquer la suppression du fichier utilisé.
La visibilité publique et l'existence d'une référence sont deux notions distinctes.

Le serveur impose `PERSONNELLE` et l'identité authentifiée à l'upload. Les images
STANDARD sont gérées par le système, pas créables/modifiables/supprimables via le
CRUD utilisateur. Plus d'image par défaut générée : un profil ou une recette sans image a `img = null` (IMG-21).

## Utilisation

Après connexion, renseigner **Authorize → bearerAuth** dans Swagger.

| Route sous `/api/v1/images/` | Usage |
|---|---|
| POST `upload/` | `multipart/form-data`, partie `file`, JWT requis ; crée une image personnelle, réponse 201 |
| PUT `{id}/fichier/` | Remplace sa propre image seulement si aucune recette déjà publiée ne la référence ; sinon 409 |
| GET `{id}/fichier/` | Public ou propriétaire ; sinon 404, même avec l'ancienne URL correcte |
| GET collection / `{id}/` | Métadonnées et accès public calculé |
| DELETE `{id}/` | Son image personnelle non utilisée, réponse 204 ; 409 si encore référencée |

Le CRUD JSON des métadonnées reste disponible ; il ne permet pas d'envoyer des
octets, de choisir un chemin ou de forcer `publicAccessible`. Une fiche créée sans
fichier renvoie 404 sur la lecture du fichier, jusqu'à un PUT `fichier/` valide.
Les clés internes de stockage ne sont jamais exposées par les DTO.
`tailleOctets` n'est plus persistée ni exposée : les limites d'entrée, de sortie réencodée
et de lecture restent contrôlées sur les octets réels, indépendamment de cette métadonnée.

Exemple d'envoi hors navigateur :

```sh
curl http://localhost:8080/api/v1/images/upload/ \
  -H 'Authorization: Bearer <JWT_ACCES>' -F 'file=@photo.png'
```

Pour rendre publique une image, affecter son ID au `imgId` de son profil ou de sa recette PUBLIC
par PUT/PATCH. Pour la désactiver, remplacer toutes ces références par une autre
image (par exemple STANDARD). Une image personnelle utilisée à plusieurs endroits
reste publique tant qu'un lien de profil ou de recette PUBLIC subsiste. Un `<img>` public peut utiliser la route
de fichier ; une galerie privée devra récupérer les octets avec le Bearer dans
le futur front, qui n'est pas encore implémenté.

## Validation du fichier

`ImageSanitizer` ignore le nom/extension et le type MIME annoncés comme preuves.
Il vérifie la signature, choisit un décodeur JPEG/PNG, contrôle les dimensions
avant décodage, décode l'image puis copie les pixels dans une nouvelle image et
la réencode. Le fichier original, ses métadonnées et d'éventuels octets ajoutés
ne sont pas stockés. Un SVG/GIF renommé `.png` reste refusé. Les extensions/types
de sortie viennent de `TypeImage`, jamais du client.

Limites par défaut centralisées sous `app.images` :
- `max-size: 5MB` : 5 Mio pour l'entrée et la sortie réencodée ; lecture bornée
  même si la taille annoncée est fausse ; dépassement 413 ;
- `max-dimension: 4096` : largeur et hauteur au plus 4096 pixels ;
- `max-pixels: 12000000` : au plus 12 millions de pixels pour borner la décompression ;
- requête multipart totale au plus 6 Mio (`spring.servlet.multipart.max-request-size`).

Si la limite de fichier change, adapter aussi la limite totale de requête. Les
formats invalides et dimensions excessives donnent 400. Un fichier absent donne
400, une fiche/fichier introuvable 404 ; les pannes disque/BDD restent des 500
génériques, sans chemin interne dans la réponse.

Cela réduit les risques de fichiers déguisés/polyglottes et de contenu actif,
mais ne garantit pas l'absence de toute vulnérabilité du décodeur. Garder le JDK
à jour ; aucun antivirus, quota global, limitation de concurrence ni bac à sable
de décodage n'est ajouté. Pas de floutage, suppression de visages ni anonymisation
dédiée : une image reste identifiable par ses pixels après réencodage.

## Stockage et suppression

Par défaut : `.data/images/` relatif au dossier de lancement du backend,
modifiable avec `IMAGE_DIRECTORY`. Dossier hors ressources statiques et ignoré
par Git. Nom aléatoire UUID, sans reprise du nom envoyé ; aucun parcours de chemin
fourni par le client. Les liens symboliques ne sont pas suivis. Sur Linux, les
nouveaux répertoires sont créés avec des droits privés au propriétaire.

Les téléchargements utilisent un type contrôlé, `nosniff`, une CSP restrictive
et `Cache-Control: no-store`. Aucun accès direct au répertoire n'est publié.
Cela ne retire pas une copie déjà téléchargée quand une image redevient privée.

Une recette déjà publiée conserve définitivement son image. Son fichier ne peut pas
être remplacé par l'API d'images, même après passage de la recette en PRIVE/ARCHIVE (409).
Première publication et remplacement prennent le même verrou sur l'image personnelle
pour ne pas valider simultanément une publication et un remplacement concurrent.

Avant suppression, `ImgRepository.isReferenced(imageId)` exécute une seule requête SQL
avec deux `EXISTS` sur `Personne.img` et `Recette.img`, sans filtre d'état des recettes.
Ce n'est ni un champ de l'entité, ni une colonne, ni un booléen persisté. Les index existants
sur `img_id` permettent une recherche ciblée, sans charger les collections Java.
Une référence existante entraîne **409**, même si l'image est privée. Une image personnelle
non référencée est supprimable par son propriétaire seulement ; les STANDARD restent protégées.

Les FK restent actives contre les ajouts concurrents. Le service force le `flush` de la
suppression et traduit uniquement les violations connues `fk_personnes_img`/`fk_recettes_img`
en 409 dans ce contexte de suppression. Les autres erreurs SQL restent techniques ;
aucune règle globale ne transforme une référence invalide à l'écriture en « image utilisée ».

TODO (23/10/2026) : DELETE d'une recette déjà publiée l'archive et ne retire pas sa référence
à l'image. Celle-ci reste donc utilisée et non supprimable. La gestion d'une bibliothèque
et une éventuelle purge sont différées ; aucun trigger, tâche planifiée ou nettoyage automatique ajouté.

Les nouveaux fichiers sont retirés au rollback SQL. En remplacement/suppression,
l'ancien fichier est supprimé **après** commit, pas avant. En cas d'échec du
nettoyage, un avertissement est journalisé et un fichier orphelin peut rester.
Ce n'est pas une transaction distribuée disque/BDD : un arrêt brutal peut aussi
laisser un orphelin. Aucun nettoyage global automatique n'est exécuté.

Attention : `ddl-auto: create-drop` reste actif. Une remise à zéro de la BDD ne
supprime pas le répertoire image. Ne pas utiliser de données importantes sans
migrations non destructives et sauvegarde cohérente de la base **et** des fichiers.
Une base existante doit être migrée explicitement pour passer de `visibilite` à
`role` et ajouter les métadonnées fichier ; aucun renommage silencieux des données.

## Vérification

`ImageSanitizerTest` contrôle formats réels, fichiers déguisés, octets ajoutés,
dimensions/pixels et lecture bornée. `ImageApiTest` utilise les vrais JWT,
contrôleurs, mappers, transactions H2 et fichiers temporaires isolés sous
`/tmp/opencode` : activation/désactivation, dernier lien, propriétaires,
remplacement, suppression, rollback, pagination, taille, MIME de sortie et refus
des liens symboliques. Les fichiers de ces tests sont nettoyés en fin de classe.
PostgreSQL réel et navigateur/front ne sont pas testés ; aucun Docker ni serveur
réseau n'est lancé par cette vérification.

Validation du 22/10/2026 : `mvn test` réussit avec **228 tests, aucun échec, aucune erreur**.
Les tests adaptés/complétés couvrent 404/403, usages privés/archivés, retrait de la dernière
référence et conservation du fichier (MVC, H2 et fichiers temporaires). Les conflits de FK
du DELETE sont simulés dans `ImgServiceDeletionTest` ; aucune concurrence réelle ni accès
PostgreSQL réel reproduit. Ce résultat n'est pas une mesure de couverture exhaustive.

Jalon du 23/10/2026 : **237 tests réussis**, dont neuf tests de publication de recette
(MVC/H2, fichier figé, archivage et deux scénarios concurrents d'édition/publication).
Les protections de taille restent testées après retrait de la métadonnée persistée `tailleOctets`.
Les images ne sont ni purgées automatiquement ni gérées via une nouvelle table de bibliothèque.
