# Recette de cuisine — TP

## Prérequis

JDK 25, et Docker + Docker Compose ou Podman (paquets `podman`, `podman-compose`,
`podman-docker` : la commande `docker` appelle Podman). Le Maven Wrapper du backend fournit la version
de Maven utilisée par le projet.

## Démarrer

À la racine du projet :

```bash
docker compose up -d --wait
```

Avec Podman (sans root) : activer une fois le socket utilisateur, utilisé par
`docker compose` : `systemctl --user enable --now podman.socket`.
Avec Docker, si la commande répond « permission denied » : `sudo docker compose up -d --wait` ;
si le service est arrêté : `sudo systemctl start docker`.

Puis dans `back/recetteCuisine` :

```bash
sh mvnw spring-boot:run
```

La clé est dans `back/recetteCuisine/.env`, ignoré par Git et chargé explicitement
par `src/main/resources/application.yaml`. Le lancement depuis la racine du dépôt
est aussi couvert. Sur une nouvelle copie du projet : copier `.env.example` en
`.env`, générer une clé avec `openssl rand -base64 32`, puis renseigner
`JWT_SECRET=valeur` sans `export` ni guillemets (syntaxe properties, pas un script shell).
Garder la même clé privée pour les prochains démarrages ; aucune clé par défaut
n'est partagée dans les ressources. Une variable d'environnement `JWT_SECRET`
peut toujours remplacer la valeur du fichier. Sous Windows : `.\mvnw.cmd spring-boot:run`.

Ce lancement fonctionne depuis le terminal de n'importe quel IDE ou sans IDE.
`spring-boot:run` prépare les classes via le cycle Maven jusqu'à `test-compile`,
ce qui exécute la copie des annotations configurée dans le `pom.xml` en
`process-classes` ; les tests ne sont pas exécutés par cette commande.
Le Wrapper et le POM sont partagés dans Git, contrairement aux réglages locaux
de lancement d'un IDE. Le premier lancement peut télécharger Maven.

Pour utiliser le bouton Run/Debug d'un IDE qui lance directement la méthode
`main`, configurer une tâche Maven `process-classes` avant le lancement.
Les réglages de ce bouton dépendent de l'IDE ; ouvrir le projet comme projet Maven
ne garantit pas que sa compilation interne exécute les plugins Maven.

Pour recharger des modifications pendant l'exécution, lancer `sh mvnw process-classes`
(Windows : `.\mvnw.cmd process-classes`). DevTools attend le signal `.reloadtrigger`
écrit dans `target/classes` après la copie des annotations, afin de ne pas redémarrer
sur des classes partiellement compilées. Une compilation au résultat identique ne
déclenche pas de redémarrage. Le rapport dans les DTO conserve sa date tant que
son contenu reste identique, pour éviter les réécritures et recompilations en boucle.

Le log `Connexion PostgreSQL OK` confirme que Java a exécuté une requête
sur la base. Une erreur de connexion fait échouer le démarrage.
Spring Boot écoute sur le port 8080 ; les contrôleurs CRUD sont sous `/api/v1/`.
Les contenus et profils publics sont consultables sans connexion. Les écritures
utilisent un JWT Bearer de 15 minutes, renouvelable avec un refresh token de
7 jours en cookie HttpOnly et rotation, y compris en profil `dev`.
La connexion utilise l'adresse mail et le mot de passe du compte créé ; plus de
compte temporaire `user` ni de HTTP Basic. Voir [le parcours de connexion](docs/authentification.md)
et [les erreurs de l'API](docs/erreurs-api.md).

## Interface Adminer

Ouvrir <http://localhost:8085> et saisir :

- Système : PostgreSQL
- Serveur : `postgres` (nom du service Docker, pas `localhost`)
- Utilisateur : `recette`
- Mot de passe : `recette`
- Base de données : `recette_cuisine`

Adminer permet d'inspecter les tables, contraintes et données, et d'exécuter du SQL.
Un jeu de démonstration est chargé si activé et si la base est vide (`JEU_ESSAI=false`
pour le désactiver). Les images STANDARD proviennent des ressources du backend ;
un profil sans image choisie reste sans image.
Les JPEG/PNG personnels sont envoyés via `POST /api/v1/images/`, partie multipart `fichier`, avec contrôle
du contenu réel et accès public seulement pendant leur utilisation. Voir
[le fonctionnement et les limites des images](docs/images.md).

## Arrêter

Arrêter Java avec Ctrl+C, puis à la racine :

```bash
docker compose down
```

Avec Docker, utiliser également `sudo` ici si l'accès le nécessite (inutile avec Podman).

PostgreSQL utilise le volume Docker nommé `recette_cuisine_data` : son contenu
survit à l'arrêt et à la recréation des conteneurs (`docker compose down` le conserve).
Spring Boot garde `ddl-auto: create-drop` : Hibernate recrée les tables des entités
au démarrage et les supprime à l'arrêt normal. Le volume ne protège donc pas ces
tables d'une remise à zéro par Java. PostgreSQL et Adminer sont exposés uniquement
sur la machine locale.

## Compiler

Dans `back/recetteCuisine` : `sh mvnw verify`.
Les tests sont désactivés par défaut dans le POM : cette commande ne prouve pas leur réussite.

## Documentation et tests V2

- [Contrats API](docs/api.md), [modèle métier](docs/modele-metier-recettes.md), [DTO/mappers](docs/dto-mappers.md).
- [Tests : commandes, isolation et limites](docs/tests.md).
- Tests du copieur : `sh mvnw test -Pcopieur`.
- Scénarios HTTP, instance dédiée déjà démarrée : `bash src/test/http/scenario.sh 18080`
  et `bash src/test/http/auth.sh 18080` depuis le backend.

Les audits datés d'octobre sont historiques (V1), pas la description du contrat actuel.
