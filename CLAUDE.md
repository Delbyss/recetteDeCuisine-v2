# Recette de cuisine — TP (Claude)

TP d'entraînement : objectif = **finir proprement**, pas sur-industrialiser. Répondre en français.

**Cerveau du projet : lire `memoire/LIRE.md` en début de session** (puis `memoire/preferences.md` et `memoire/actuel/INDEX.md` ; le reste à la demande).

## Refonte V2 (depuis le 2026-11-02)
Projet recodé petit à petit par l'utilisateur pour maîtriser son code, plus simple. Ancien code : dossier `../recetteDeCuisineOld/` **supprimé le 2026-11-16** (inutile selon l'utilisateur) ; il reste sur GitHub privé `Delbyss/recetteDeCuisine` (sans le jalon non commité du 23/10). Ce dossier : git depuis le 2026-11-03, remote GitHub privé `Delbyss/recetteDeCuisine-v2` depuis le 2026-11-16 (commit/push seulement sur demande).
- Copiés intégralement : `models/` (aujourd'hui `persistance/entities|enums|commons`), `dtos/` (mappers compris), `utils/copiecontraintes`, `utils/openapi` (`GlobalSchema`, aujourd'hui dans `api/config/documentation/`), `repositories/commons`, exceptions + `KnownConflict` (rangés dans `service/commons/exceptions/`) + interface `Service` de `service/commons`, ressources, pom.
- Repris de Old par Claude le 2026-11-03 (demande de l'utilisateur, commit `68de96e`, à valider via `rapport-reprise-2026-11-03.html`) : services CRUD et règles simples, contrôleurs hors Img, `auth/` complet, `GlobalExceptionHandler` découpé par couche, config OpenAPI, requêtes de repositories nécessaires. Encore vides : `RecettePublication`, `RecetteContenuUpdater` (devenus inutiles). Images faites le 2026-11-04 (voir ci-dessous).
- Droits d'accès refaits le 2026-11-04 (après retrait de la version reprise de Old) : lecture filtrée par requêtes `findVisible`/`findAllVisible` des repositories (publique ou à moi), écriture réservée au `proprietaire` (403) dans `AbstractService`. `Personne` : profil public sans mail (mail seulement via `/auth/me/`), modifiable par soi seul ; `RecetteTag` : droits de sa recette.
- Recette complète (2026-11-04) : POST/PUT/PATCH `/recettes/` portent ingrédients, étapes, ustensiles et noms de tags (liste envoyée = remplacement, absente en PATCH = inchangée) via `RecetteService.createWith/updateWith(…, Contenu)` ; recette figée dès le premier avis (409, seul l'état change). Routes `/etapes/`, `/ingredients/`, `/ustensiles/`, `/recette-tags/` et `DELETE /personnes/{id}/` (pas de suppression de compte dans ce TP) retirées, avec leur code devenu inutile.
- Images (2026-11-04) : `ImgController` (POST multipart `fichier`, galerie GET, GET {id}, GET {id}/fichier/, DELETE), `service/img/` (ImgService(+Impl), ImageSanitizer : signature `TypeImage` + décodage + réencodage, LocalImageStorage : disque `.data/images` suivant la transaction, ImagesStandard : chaque fichier de `resources/images/standard/` devient une image STANDARD au démarrage). Visibilité `ImgRepository.VISIBLE` (défaut, à moi, recette visible, profil) ; `Img.utilisee` (@Formula) bloque la suppression (409) ; on n'attache que ses images ou une STANDARD. `archive`/`publicAccessible` retirés, DTO d'écriture d'image supprimés.
- Avis, commentaires, tri (2026-11-05) :
  - Avis = note 1-5 + `texte` facultatif, un par personne et par recette, sous `/recettes/{id}/avis/{personneId}/` ; auteur = moi, recette = chemin (plus d'identifiants dans le corps) ; modifiable et supprimable par son auteur seul ; `dateAvis` = dernière modification ; pas sur sa propre recette. Le gel ne dépend que des avis (supprimer le dernier dégèle). `Recette.nombreAvis` et `noteMoyenne` (@Formula).
  - Commentaire (nouveau, `associations/`) sous `/recettes/{id}/commentaires/` : plusieurs par personne, permis sur sa recette, jamais modifié, ne fige pas ; DELETE = `supprime = true` + texte effacé (ligne gardée pour la discussion).
  - Consultations = vues seulement (lecture seule : `GET /consultations/`, `GET /consultations/{recetteId}/`, les miennes) ; `POST /recettes/{id}/vue/` crée ou met à jour la date (200 à chaque appel, upsert SQL `on conflict`, demandé le 2026-11-05 malgré ERR-08, seulement pour la vue).
  - Tags (2026-11-05) : gérés seulement par les recettes (`POST /tags/` retiré) ; supprimés de la base quand plus aucune recette ne les utilise (`TagRepository.deleteInutilises`, concurrence → 409 `TAG_LINK`). `GET /tags/?nom=` = autocomplétion (début du nom), tri par défaut `nombreRecettesPubliques` (@Formula, publiques seulement) ; `GET /recettes/?tag=`. Nom de tag invalide : 400 sur `tags[i]` (`BadRequestException.surChamp`).
  - Verrou de version : remplacer une liste force `version + 1` (`OPTIMISTIC_FORCE_INCREMENT` dans `RecetteServiceImpl.remplacer`). Dates : `Horodatage.maintenant()` (tronqué à la microseconde) partout hors auth.
  - Favoris séparés (entité `Favori`) : `PUT/DELETE/GET /recettes/{id}/favori/` (idempotents, sa propre recette permise), `GET /favoris/` = mes recettes favorites (résumé).
  - Verrou de version : `version` renvoyée par le front en PUT/PATCH comparée à la base (409 si différente, pas de contrôle si absente) dans `CrudControllerSupport`.
  - Mail non modifiable et `PUT /personnes/{id}/mot-de-passe/` : 501 (`NotImplementedException`, pas disponible dans ce TP). Pseudo unique sans casse (`uk_personnes_pseudo` + contrôle service).
  - Limites : 50 ingrédients, 50 étapes, 30 ustensiles, 10 tags (constantes de `Recette`) ; pages de 100 au plus. Pas de protection contre les essais de mots de passe (choix du TP).
  - Liste des recettes : `?auteurId=` (mes recettes = mon id) ; `auteurPseudo`/`auteurImgId` dans la liste et le détail, auteur chargé par `@EntityGraph` (une seule requête).
  - Tri : `CrudControllerSupport.triSurDto` n'accepte que les champs simples du DTO renvoyé qui existent dans l'entité (`xxxId` → `xxx.id`), sinon 400.
  - `archive` retiré partout (`EtatRecette.ARCHIVE`, `Personne.archive`, contrôles de connexion/refresh).
- Tests de Old repris le 2026-11-03 comme guide, puis retirés le 2026-11-04 (ils décrivaient l'ancienne API) avec le profil `guide` ; remplacés par le scénario HTTP `src/test/http/scenario.sh`. Non repris : `models/validators` (`ValidDateRange`/`DateRangeValidator`, venus de Library : vérifie qu'une date de fin ne précède pas la date de début, inutile ici ; supprimés par l'utilisateur le 2026-11-02), utils console (`AffichageConsole`, `LectureConsole`, `EnumUtils`, `UtilIterator`), `back/espaceTemporaireIa/`.
- **Structure V2** (sous `cdad.projet.recettecuisine`), lue de haut en bas = trajet d'une requête :
  - `api/` : `controllers/`, `dtos/`, `mappers/` (à côté des DTO, mêmes sous-dossiers que les autres couches), `erreurs/` (GlobalExceptionHandler), `config/` (OpenAPI).
  - `service/` : métier, interface et `Impl` côte à côte (pas de dossier `impl/`).
  - `persistance/` : `entities/` (uniquement les tables), `enums/`, `commons/` (classes mères JPA) et `repositories/` (plus de dossier `models/` depuis le 2026-11-03).
  - `auth/` : tout ce qui touche la connexion — à la racine `AuthController` (HTTP seulement : cookie, en-têtes) et `AuthService(+Impl)` (login/refresh/logout, renvoie les deux jetons), `dtos/`, `config/` (ApiSecurityConfig, AuthProperties, SecurityErrorHandlers, AuthOriginFilter), `access/` (jeton d'accès 15 min : AccessTokenService(+Impl), AccessTokenFilter), `refresh/` (refresh token 7 j : entité/repo/service), `identite/` (PersonnePrincipal, PersonneUserDetailsService, CurrentPersonne).
  - `utils/` : outillage (copieur de règles uniquement ; `DatabaseConnectionCheck` supprimé le 2026-11-03, doublon du démarrage Hibernate).
  - Dans chaque couche, mêmes sous-dossiers : `recette/` (Recette, Etape, Ingredient, Tag, Ustensile), `associations/` (Avis, Commentaire, Consultation, Favori, RecetteTag), `commons/` ; Personne et Img à la racine de la couche (seuls pour l'instant). Pas de suffixe `Entity`.
  - Compiler avec `sh mvnw -q process-classes` (met aussi à jour les rapports DTO).
- Rôle de Claude : guider, expliquer, comparer avec Old pour éviter les oublis de contrôle ; ne pas recoder à sa place sans demande.

## Stack
Backend seul : `back/recetteCuisine` (Java 25, Spring Boot 4.1.1, JPA, Validation, Security JWT, PostgreSQL via `docker-compose.yml`, `ddl-auto: create-drop`). `front/` vide. Package `cdad.projet.recettecuisine`. Lancement : `README.md`.

## Règles absolues
- Pas de commit/push sans demande. Tests **désactivés par défaut** (`maven.test.skip`, ni compilés ni lancés, même par `mvn test`) ; Claude ne les lance que si besoin :
  - `sh mvnw test -Pcopieur` : tests du copieur (`utils/copiecontraintes`), doivent passer (54 au 2026-11-10).
  - Avant de retoucher le copieur : lire `back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/utils/copiecontraintes/CAS-COPIEUR.md` (cas couverts = logique à respecter, cas à reprendre, code à nettoyer) et le tenir à jour.
  - `bash src/test/http/scenario.sh [port]` (appli lancée, depuis `back/recetteCuisine`) : scénario HTTP de toute l'API (372 vérifications au 2026-11-10, doivent toutes passer) ; `auth.sh [port]` pour l'authentification (35) ; fonctions communes dans `support.sh` (voir `docs/tests.md`). Tester depuis un jar copié hors de `target/` (piège VS Code) ; si l'appli de l'utilisateur tourne, lancer le jar dans un schéma à part (`currentSchema=scenario` + `hibernate.default_schema=scenario` + `hbm2ddl.create_namespaces=true`), sinon create-drop casse sa base.
- Prévenir avant d'étendre le périmètre. Préserver `back/espaceTemporaireIa/` et les audits.

## Délégation GPT
`gpt-delegue [-w] [-e low|medium|high] "consigne"` (Codex, abonnement ChatGPT). Pour lectures larges, synthèses, tâches mécaniques bien cadrées ; toujours contrôler derrière, surtout sur les bugs.
