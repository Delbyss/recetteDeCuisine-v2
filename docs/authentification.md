# Connexion, JWT, refresh token et droits

## Choix retenu

Spring Security + JWT Bearer court et refresh token avec rotation, conformément
à la demande utilisateur du 21 octobre 2026. Cette version remplace la session
HTTP et l'ancienne route `auth/csrf/`, pas les contrôles de propriétaire.
Référence : `~/Projects/work/java/template/last-projet/backend-java-spring-boot`,
snapshot Git `8718967`, notamment `AuthController`, `JwtUtils`, `RefreshToken`
et `RefreshTokenServiceImpl`. Les fichiers sources étant absents du dossier de
travail, lecture via `git show`, sans restauration ni modification de cet exemple.
Le catalogue `java-socle` et les anciennes archives Library/Jurassic/WS ne
contenaient pas ce mécanisme : la première recherche était incomplète.

Connexion par adresse mail et mot de passe ; comptes dans la table Personne.
Le mail est normalisé par `strip().toLowerCase(Locale.ROOT)` et unique en base.
Le pseudo est un nom d'affichage, pas un identifiant de connexion unique.
Une base existante avec des mails non normalisés/doublons nécessite une migration
explicite avant activation ; aucune donnée existante n'est corrigée silencieusement.

BCrypt est partagé entre inscription et vérification du mot de passe. Minimum
8 caractères à l'inscription, maximum 72 octets UTF-8. Aucun mot de passe brut
n'est stocké ; ni brut ni hachage dans les réponses. Le principal Spring
conserve l'ID stable, et le hachage est effacé après authentification.

## Deux jetons, pas deux cookies d'authentification

- **Accès** : JWT signé HS256, émetteur `recette-cuisine`, ID stable du compte,
  dates et identifiant aléatoire. Pas de mail/mot de passe dans le JWT. Expiration
  absolue de **15 minutes**, non prolongée par les requêtes. Le client l'envoie
  dans `Authorization: Bearer <accessToken>` aux routes privées.
- **Renouvellement** : 32 octets aléatoires, jeton opaque dans le cookie
  `recette_refresh`, **HttpOnly**, **SameSite=Strict**, limité au chemin
  `/api/v1/auth/` (préfixé du contexte si configuré). Le navigateur le transmet
  automatiquement à `refresh/` et `logout/`. Seul son hash SHA-256 est en base.
  Durée **7 jours glissants**, renouvelée à chaque rotation ; pas de maximum
  absolu de connexion distinct. Chaque jeton consommé est révoqué et remplacé.

Réutiliser un ancien refresh révoque toute sa famille de renouvellement, pas
tous les appareils du compte. Cela détecte une réutilisation potentielle,
pas forcément un vol : deux refresh concurrents du même client produisent aussi
ce refus. Le futur front doit donc centraliser et sérialiser le renouvellement.
Les accès JWT déjà émis restent valides au maximum jusqu'à leur expiration,
y compris après logout/révocation du refresh. Le client doit effacer son JWT
local à la déconnexion. Un compte supprimé/archivé est cependant refusé dès la
requête suivante : le filtre recharge le compte actif à chaque requête Bearer.

Adaptations de sécurité par rapport à l'exemple :
- révocation conservée malgré le rejet 401 (`noRollbackFor` ciblé), au lieu
  d'être annulée par une exception runtime dans la transaction ;
- verrou du compte pendant création/rotation/révocation pour sérialiser les
  différentes générations, y compris avec plusieurs instances partageant la base ;
- **pas de refresh brut dans le JSON** : le dupliquer dans le corps pour les
  clients mobiles le rendrait lisible par JavaScript malgré le cookie HttpOnly.
  Ce chantier cible le navigateur ; pas de contrat mobile ajouté ;
- pas de clé JWT par défaut ni de capture générale transformant une panne SQL en 401.

## Protection des routes à cookie

Les requêtes métier n'utilisent que le Bearer explicite, jamais le cookie refresh
ni un ancien `JSESSIONID`. Pas de session HTTP créée par la sécurité.
Login/refresh/logout exigent `Content-Type: application/json`. `AuthOriginFilter`
rejette une origine différente (schéma, hôte, port) et les requêtes Fetch Metadata
`cross-site`/`same-site` : seul le même origin navigateur est autorisé. Aucun CORS
cross-origin n'est ouvert. Un formulaire HTML ne peut donc pas remplacer ces
requêtes JSON ; une requête JavaScript étrangère avec JSON nécessite un preflight
que l'application n'autorise pas. Les clients curl/Postman sans Origin restent
acceptés avec JSON. Il ne faut pas ouvrir CORS plus tard sans adapter cette politique.

Le filtre CSRF à jeton de session est retiré, mais pas la protection des routes
à cookie. HttpOnly/SameSite/rotation ne rendent pas un jeton volé inutilisable
et ne résolvent pas une XSS. HTTPS reste indispensable.

## Parcours depuis Swagger

Ouvrir <http://localhost:8080/swagger-ui/index.html> après lancement du backend.

1. Créer le compte avec **POST `/api/v1/personnes/`**, sans préparation CSRF :

   ```json
   {"pseudo":"Cuisinier","adresseMail":"test@example.com","motDePasse":"Test1234!"}
   ```

    `imgId` est facultatif. Sans choix, la personne n'a pas d'image (`null`, IMG-21).
    Une image choisie à l'inscription doit être STANDARD et exister. L'inscription retourne un
   profil public, sans mail ni mot de passe ; elle ne connecte pas automatiquement.
2. Exécuter **POST `/api/v1/auth/login/`** :

   ```json
   {"adresseMail":"test@example.com","motDePasse":"Test1234!"}
   ```

   Réponse 200 : `{"accessToken":"…","tokenType":"Bearer","expiresAt":"…"}`,
   en-tête `Authorization: Bearer …` comme l'exemple, et cookie refresh HttpOnly.
   Réponse `Cache-Control: no-store`. Pas de refresh dans le corps.
3. Dans **Authorize → bearerAuth**, coller **seulement la valeur accessToken**.
   Swagger ajoute ensuite `Authorization: Bearer …` aux requêtes protégées.
   **GET `/api/v1/auth/me/`** retourne les informations privées du compte.
4. Après expiration, **POST `/api/v1/auth/refresh/`**, type JSON, corps `{}`.
   Le navigateur envoie le cookie, même sans Bearer valide. Nouveau JWT et nouveau
   cookie ; remettre la nouvelle valeur dans Authorize. Swagger ne renouvelle pas
   automatiquement le JWT : ce sera le rôle du client HTTP du futur front.
5. **POST `/api/v1/auth/logout/`**, type JSON, corps `{}` : 204, révocation de la
   famille et effacement du cookie. Effacer aussi la valeur Authorize.

Le cookie HttpOnly n'est pas à saisir dans Swagger. Ne pas envoyer le refresh
comme Bearer. Un client hors navigateur doit gérer les `Set-Cookie`/`Cookie`
dans son gestionnaire de cookies. Le futur front (actuellement vide) devra ajouter
le Bearer aux requêtes privées, gérer un renouvellement à la fois et remplacer
son JWT après refresh. Aucun stockage localStorage n'est ajouté : privilégier
la mémoire pour le JWT d'accès. L'usage actuel est même origine, sans CORS ajouté.

## Qui peut faire quoi ?

| Ressource | Lecture | Écriture |
|---|---|---|
| Recettes, ingrédients, étapes, ustensiles, liens de tags | Recette PUBLIC ou son auteur | Auteur de la recette concernée |
| Profils Personne (`PersonneLectureDto`) | Publique, sans adresse mail | Son propre compte |
| `auth/me/` (`PersonneCompteDto`) | Compte connecté uniquement, avec son mail | — |
| Avis | Recette PUBLIC ou auteur de la recette | Auteur de l'avis, avec accès à la recette |
| Consultations, historique et favoris | Leur personne uniquement | Leur personne uniquement |
| Images | STANDARD publiques ; personnelles publiques si utilisées, sinon à soi | Propriétaire uniquement ; STANDARD non modifiables par ces routes |
| Tags globaux | Publique | Création/réutilisation connectée, pas de renommage/suppression directe |

Les listes de consultations et d'images sont filtrées en requête avant pagination,
y compris leur total. Les octets image ont les mêmes contrôles que leurs
métadonnées : [détails images](images.md). Une image privée est masquée en 404 aux non-propriétaires,
anonymes compris ; une image publique reste lisible, mais ses mutations par un autre compte
renvoient 403. Les écritures anonymes restent protégées en 401 par la chaîne d'authentification.
Le propriétaire d'une recette n'obtient pas la liste de ses
lecteurs ou des personnes l'ayant mise en favori. Les accès par clé à l'activité
d'autrui sont refusés avant recherche,
qu'elle existe ou non : une différence 403/404 ne doit pas révéler un lecteur/favori.
Le nombre de vues agrégé reste à concevoir : le modèle actuel garde une dernière
vue par personne, pas un compteur
de toutes les visites. Aucun nombre fictif ni enregistrement de vue sur un simple
GET n'est ajouté dans ce chantier.

`ResourcePermissions` est appliqué dans `AbstractService`, avant et après mutation,
ainsi qu'avant suppression. Une identité reçue dans le JSON ne remplace jamais
le principal authentifié. Les contrôles portent aussi sur les enfants et sur les références
d'images : changer `recetteId`/`auteurId` ne contourne pas le propriétaire.
Le compte actif est revérifié par le filtre à chaque requête portant un JWT ;
si supprimé/archivé, l'accès est rejeté. Ce ne sont pas de nouvelles
validations générales Bean Validation de l'état fusionné du PATCH.

## Tags

POST `tags/` avec `{"nom":"Facile"}` retourne le même tag si ce nom exact existe
(200), sinon le crée (201). Casse et espaces restent significatifs, comme la
contrainte SQL existante. Un auteur ajoute/retire le lien `recette-tags/` sur sa
recette ; remplacer un tag consiste à créer/réutiliser l'autre et changer le lien,
pas à renommer un tag partagé par toutes les recettes.

Si deux créations concurrentes passent la recherche préalable, la contrainte
unique protège la base ; une réponse 409 explicite invite à réessayer pour
réutiliser le tag créé entre-temps. La purge automatique des tags orphelins n'est
pas ajoutée : la coordonner avec la création/réutilisation et les liens concurrents
demande plus qu'une suppression naïve. Les tags inutilisés peuvent rester en base.

## Vérifications et limites

21 octobre 2026 : `sh mvnw -B -Djava.io.tmpdir=/tmp/opencode clean verify`, **204 tests réussis**, zéro
échec/erreur/skipped, JAR construit. Tests de la vraie chaîne de filtres,
authentification BCrypt, signature/expiration JWT, rotation refresh, origine,
déconnexion, comptes supprimés/archivés, profils publics, activités privées, droits
recettes/enfants et tags. Métadonnées/repositories JPA construits hors ligne.
Les repositories des tests HTTP d'authentification sont simulés. `RefreshTokenPersistenceTest`
utilise en plus une base H2 mémoire dédiée : vrais flush/commits, révocation
après rejet, expiration, cascade de suppression et deux rotations concurrentes.
Ce n'est pas une validation de ces scénarios sur PostgreSQL.
Les tests images utilisent aussi de vrais fichiers et transactions H2 isolés.

Ne pas démarrer contre des données importantes : la configuration générale reste
`ddl-auto: create-drop`. Aucun serveur réseau, Docker ni PostgreSQL n'est lancé.
Au démarrage, `JWT_SECRET` obligatoire : Base64 d'au moins 32 octets aléatoires,
par exemple généré avec `openssl rand -base64 32`, gardé privé hors Git. Changer
la clé invalide les JWT existants. Ne pas copier une clé d'exemple en production.
Le fichier local `back/recetteCuisine/.env` est importé explicitement comme un
fichier properties par `application.yaml`, depuis le backend ou la racine du
dépôt. Copier `.env.example` et renseigner `JWT_SECRET=valeur` sur une nouvelle
machine, sans `export`/guillemets. Une variable d'environnement peut surcharger
le fichier. Aucun chargement automatique de dotenv n'est supposé.
`app.auth.access-ttl` et `refresh-ttl` centralisent les durées.
Pour un déploiement : HTTPS indispensable, cookie Secure explicitement
configuré (`AUTH_COOKIE_SECURE=true`), origine reconstruite correctement derrière
un proxy de confiance (ne pas croire des en-têtes Forwarded arbitraires), réseau maîtrisé et
migrations non destructives. Limitation des tentatives de connexion, vérification
de mail, récupération/changement de mot de passe et déploiement multi-instance
ne sont pas implémentés. Pas de purge planifiée des anciens refresh : garder
les traces de famille nécessaires à la détection de réutilisation avant d'ajouter
un nettoyage. Pas de garantie contre le vol d'un cookie ou une machine compromise.
