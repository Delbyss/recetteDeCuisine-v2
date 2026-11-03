# Recette de cuisine — TP (Claude)

TP d'entraînement : objectif = **finir proprement**, pas sur-industrialiser. Répondre en français.

**Cerveau du projet : lire `memoire/LIRE.md` en début de session** (puis `memoire/preferences.md` et `memoire/actuel/INDEX.md` ; le reste à la demande).

## Refonte V2 (depuis le 2026-11-02)
Projet recodé petit à petit par l'utilisateur pour maîtriser son code, plus simple. **Référence de l'ancien code : `../recetteDeCuisineOld/`** (garde le `.git`, le remote GitHub et le jalon non commité ; ne pas modifier). Ce nouveau dossier a un git **local** depuis le 2026-11-03 (aucun remote ; commit seulement sur demande).
- Copiés intégralement : `models/` (aujourd'hui `persistance/entities|enums|commons`), `dtos/` (mappers compris), `utils/copiecontraintes`, `utils/openapi` (`GlobalSchema`, aujourd'hui dans `api/config/openapi/`), `repositories/commons`, exceptions + `KnownConflict` (rangés dans `service/commons/exceptions/`) + interface `Service` de `service/commons`, ressources, pom.
- Repris de Old par Claude le 2026-11-03 (demande de l'utilisateur, commit `68de96e`, à valider via `rapport-reprise-2026-11-03.html`) : services CRUD et règles simples, `ResourcePermissions` (sans règles d'image), contrôleurs hors Img, `auth/` complet, `GlobalExceptionHandler` découpé par couche, config OpenAPI, requêtes de repositories nécessaires. Encore vides : images (`ImgController`, `service/img/*`), `RecettePublication`, `RecetteContenuUpdater`, `AbstractRecipeElementService`.
- Tests de Old repris le 2026-11-03 comme guide (voir Règles absolues). Non repris : `models/validators` (`ValidDateRange`/`DateRangeValidator`, venus de Library : vérifie qu'une date de fin ne précède pas la date de début, inutile ici ; supprimés par l'utilisateur le 2026-11-02), utils console (`AffichageConsole`, `LectureConsole`, `EnumUtils`, `UtilIterator`), `back/espaceTemporaireIa/`.
- **Structure V2** (sous `cdad.projet.recettecuisine`), lue de haut en bas = trajet d'une requête :
  - `api/` : `controllers/`, `dtos/`, `mappers/` (à côté des DTO, mêmes sous-dossiers que les autres couches), `erreurs/` (GlobalExceptionHandler), `config/` (OpenAPI).
  - `service/` : métier, interface et `Impl` côte à côte (pas de dossier `impl/`) ; `ResourcePermissions` à la racine (règles d'accès = métier).
  - `persistance/` : `entities/` (uniquement les tables), `enums/`, `commons/` (classes mères JPA) et `repositories/` (plus de dossier `models/` depuis le 2026-11-03).
  - `auth/` : tout ce qui touche la connexion — `AuthController` à la racine, `dtos/`, `config/` (ApiSecurityConfig, AuthProperties, SecurityErrorHandlers, AuthOriginFilter), `jwt/` (JwtUtils, AuthJwtFilter), `refresh/` (RefreshToken entité/repo/service), `identite/` (PersonnePrincipal, PersonneUserDetailsService, CurrentPersonne).
  - `utils/` : outillage (copieur de règles uniquement ; `DatabaseConnectionCheck` supprimé le 2026-11-03, doublon du démarrage Hibernate).
  - Dans chaque couche, mêmes sous-dossiers : `recette/` (Recette, Etape, Ingredient, Tag, Ustensile), `associations/` (Avis, Consultation, RecetteTag), `commons/` ; Personne et Img à la racine de la couche (seuls pour l'instant). Pas de suffixe `Entity`.
  - Compiler avec `sh mvnw -q process-classes` (met aussi à jour les rapports DTO).
- Rôle de Claude : guider, expliquer, comparer avec Old pour éviter les oublis de contrôle ; ne pas recoder à sa place sans demande.

## Stack
Backend seul : `back/recetteCuisine` (Java 25, Spring Boot 4.1.1, JPA, Validation, Security JWT, PostgreSQL via `docker-compose.yml`, `ddl-auto: create-drop`). `front/` vide. Package `cdad.projet.recettecuisine`. Lancement : `README.md`.

## Règles absolues
- Pas de commit/push sans demande. Tests **désactivés par défaut** (`maven.test.skip`, ni compilés ni lancés, même par `mvn test`) ; Claude ne les lance que si besoin :
  - `sh mvnw test -Pcopieur` : tests du copieur (`utils/copiecontraintes`), doivent passer (39 au 2026-11-03).
  - `sh mvnw test -Pguide` : tous les tests repris de Old, rattachés aux packages V2 ; les échecs de compilation = liste des oublis de la refonte (méthodes/classes encore absentes), à ne pas « corriger » en modifiant les tests.
- Prévenir avant d'étendre le périmètre. Préserver `back/espaceTemporaireIa/` et les audits.

## Délégation GPT
`gpt-delegue [-w] [-e low|medium|high] "consigne"` (Codex, abonnement ChatGPT). Pour lectures larges, synthèses, tâches mécaniques bien cadrées ; toujours contrôler derrière, surtout sur les bugs.
