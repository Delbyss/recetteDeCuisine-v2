# Images — V2

État relu le 10 novembre 2026. Formats acceptés : JPEG et PNG.

## Rôles, visibilité et utilisation

- `STANDARD` : image système sans propriétaire, lisible et utilisable par tous.
- `PERSONNELLE` : appartient au compte ayant envoyé le fichier.
- Une image personnelle est lisible par son propriétaire, par les lecteurs d'une recette visible qui l'utilise, ou par tous si elle illustre un profil.
- Une galerie ne contient que les images STANDARD et celles du compte connecté, pas toutes les images publiques.
- Une image publique d'autrui reste inutilisable sur ses propres ressources : lire et réutiliser sont deux droits distincts.
- Une image masquée donne 404 en lecture ; une réutilisation personnelle interdite donne 403.
- `utilisee` est calculé par `@Formula` à partir des références de profil/recette, y compris privées. Il bloque la suppression en 409. Le champ `publicAccessible` et l'archivage ont été retirés.

Les profils/recettes sans image restent à null. Les fichiers de `src/main/resources/images/standard/` alimentent les images STANDARD au démarrage.

## Routes sous `/api/v1/images/`

| Méthode/chemin | Contrat |
|---|---|
| POST collection | Multipart, partie `fichier`, JWT requis ; 201 |
| GET collection | Galerie paginée |
| GET `{id}/` | Métadonnées, si visible |
| GET `{id}/fichier/` | Octets avec les mêmes droits de lecture |
| DELETE `{id}/` | Sa propre image personnelle inutilisée ; 204 |

Pas de route `upload/`, pas de partie `file`, pas de PUT de fichier ni de CRUD JSON des métadonnées.

```sh
curl http://localhost:8080/api/v1/images/ \
  -H 'Authorization: Bearer <JWT_ACCES>' -F 'fichier=@photo.png'
```

Pour changer l'illustration, envoyer une nouvelle image puis modifier `imgId`. Une image référencée par plusieurs ressources reste utilisée jusqu'au retrait du dernier lien. Une recette notée interdit aussi le changement d'image.

## Traitement et limites par défaut

`ImageSanitizer` contrôle la signature, les dimensions avant décodage, décode puis réencode les pixels dans une nouvelle image. Le nom, l'extension et le MIME annoncés ne font pas foi. Les métadonnées et octets ajoutés à l'original ne sont pas recopiés.

- Entrée du service : 5 Mio maximum ; octets réellement lus bornés.
- Dimensions : 4096 pixels maximum sur chaque côté ; 12 000 000 pixels maximum au total.
- Multipart Spring : fichier 6 Mio maximum, requête 7 Mio maximum.
- Format/dimensions invalides ou fichier vide : 400 ; taille excessive : 413.

Le code actuel ne refait pas un contrôle de taille maximale sur la sortie réencodée ni sur la lecture disque : ne pas promettre ces garanties.

## Stockage et transactions

`.data/images` par défaut, surcharge `IMAGE_DIRECTORY`. Clé choisie par le serveur, UUID et extension contrôlée ; aucune clé disque exposée par l'API.
`LocalImageStorage` refuse une clé normalisée dont le parent n'est pas le dossier configuré. Il n'implémente pas de contrôle explicite général des liens symboliques ni de permissions POSIX spécifiques.

Nouveau fichier : retiré si la transaction SQL est annulée. Suppression : fichier effacé après commit seulement. Un échec de nettoyage est journalisé ; un arrêt brutal peut laisser un orphelin. Pas de purge automatique.

Réponse fichier : MIME contrôlé, `X-Content-Type-Options: nosniff`, cache **privé une heure**. Un changement de visibilité ne retire pas une copie déjà téléchargée ou mise en cache.

Les pannes disque restent des erreurs techniques génériques. La remise à zéro SQL (`create-drop`) ne nettoie pas automatiquement le dossier d'images.

## Vérifications

Le scénario HTTP vérifie les parcours images ; il ne prouve pas à lui seul les compensations disque/transaction. Les anciens `ImageApiTest`/`ImageSanitizerTest` cités dans les bilans V1 ne sont plus présents. Voir [tests et limites](tests.md).
