# Authentification et droits — V2

Contrat relu le 10 novembre 2026. Implémentation dans `auth/`, inscription dans `service/InscriptionServiceImpl`.

## Inscription et connexion

POST `/api/v1/personnes/` est public : pseudo, adresse mail et mot de passe ; `imgId` facultatif, uniquement une image STANDARD pour une inscription anonyme. Le pseudo est unique sans casse. Le mail est normalisé et unique. L'inscription ne connecte pas automatiquement.

Mot de passe : minimum 8 caractères, maximum 72 octets UTF-8 pour BCrypt ; brut et hachage absents des réponses. `@TexteBrut` empêche le nettoyage JSON d'altérer le mot de passe. Connexion par mail, pas par pseudo.

```json
{"adresseMail":"test@example.com","motDePasse":"Test1234!"}
```

POST `/api/v1/auth/login/` reçoit ce JSON et renvoie :

```json
{"accessToken":"…","tokenType":"Bearer","expiresAt":"…"}
```

La réponse contient aussi `Authorization: Bearer …`, `Cache-Control: no-store` et un cookie refresh. GET `/api/v1/auth/me/` avec le Bearer renvoie le compte privé, mail inclus. Les autres profils sont publics sans mail.

## Deux jetons

- Accès : JWT HS256, émetteur `recette-cuisine`, ID du compte et expiration ; 15 minutes par défaut. Le client l'envoie explicitement dans `Authorization: Bearer …`.
- Refresh : 32 octets aléatoires, opaque, seul le hash SHA-256 est stocké. Cookie `recette_refresh`, HttpOnly, SameSite=Strict, chemin `/api/v1/auth/` préfixé du contexte éventuel. Secure sous HTTPS ou avec `AUTH_COOKIE_SECURE=true`.
- Durée refresh : 7 jours glissants par défaut, nouvelle échéance à chaque rotation ; pas de durée absolue distincte.
- Aucun refresh dans le JSON. Aucun cookie refresh ou ancien `JSESSIONID` n'authentifie les routes métier.

POST `/api/v1/auth/refresh/`, JSON `{}`, échange le cookie contre un nouveau JWT et un nouveau cookie. Un ancien Bearer invalide ne bloque pas cette route.

Chaque login crée une famille. Réutiliser un refresh consommé révoque sa famille, y compris le nouveau jeton déjà émis. Le rejet 401 conserve la révocation grâce à `noRollbackFor`. Un verrou SQL sur le compte sérialise création, rotation et révocation. Deux refresh concurrents peuvent donc invalider la famille : le front doit sérialiser ses renouvellements.

POST `/api/v1/auth/logout/`, JSON `{}`, révoque la famille et efface le cookie ; 204 même sans cookie valide. Les JWT d'accès déjà émis restent valides jusqu'à leur expiration. Le filtre recharge le compte à chaque requête Bearer ; un compte absent ne reste pas authentifié. Il n'y a plus de champ d'archivage du compte.

## Origine et chaîne de sécurité

Login/refresh/logout exigent un type JSON et une origine exacte (schéma, hôte, port). Une origine étrangère ou `Sec-Fetch-Site: cross-site/same-site` est refusée. curl/Postman sans Origin restent acceptés avec JSON. Aucun CORS cross-origin ouvert.

Bearer invalide ou vide → 401, y compris sur une route publique. Un schéma Basic étranger est ignoré : il ne connecte pas et ne bloque pas à lui seul une route publique. Les pannes techniques ne sont pas transformées en mauvais identifiants.

## Droits métier

| Ressource | Lecture | Écriture |
|---|---|---|
| Recette | Publique ou à moi | Auteur ; gel dès un avis |
| Avis/commentaires | Recette visible | Auteur de l'activité ; avis interdit sur sa propre recette |
| Historique/favoris | Les miens sur recettes visibles | Moi ; suppression de favori permise même après masquage |
| Personne | Profil public sans mail | Mon compte |
| Image | STANDARD, à moi, profil ou recette visible | Utilisation personnelle réservée au propriétaire ; suppression si inutilisée |
| Tag | Lié à une recette visible | Géré par le contenu des recettes |

Un avis/commentaire sur une recette devenue privée n'est plus accessible à son auteur si ce dernier n'est pas propriétaire de la recette. Ce comportement actuel doit être distingué d'une décision future sur le retrait des activités masquées.

## Configuration et limites

`JWT_SECRET` obligatoire : Base64 d'au moins 32 octets aléatoires, sans clé de secours. Le fichier local `.env` est importé en properties, pas exécuté comme shell. Les durées sont configurées dans `app.auth`.

Mail non modifiable : changement demandé → 501 ; mail inchangé accepté. Changement de mot de passe → 501. Suppression de compte, récupération/vérification du mail et limitation des tentatives ne sont pas implémentées dans ce TP. Pas de purge planifiée des refresh.

## Tests

`src/test/http/auth.sh` couvre les cookies, rotation/rejeu, révocation persistée, logout, droits Bearer/origine et conservation des mots de passe bruts. `scenario.sh` couvre les parcours métier avec A/B/C. Voir [exécution et limites](tests.md).
Les anciens bilans de 204 tests et les suites H2 d'octobre ne décrivent pas la suite V2 présente.
