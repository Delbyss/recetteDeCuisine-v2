# Actuel — objectif et travail en cours

**Objectif** : terminer le TP backend recettes proprement (pas de sur-industrialisation). Front vide, hors périmètre pour l'instant.

**Refonte V2 (2026-11-02 → 2026-11-03)** : dépôt git local (aucun remote). `63c1d89` = socle avant reprise ; `68de96e` = reprise par Claude (demande de l'utilisateur) des services CRUD, contrôleurs (hors Img), auth et gestion d'erreurs, **à valider par l'utilisateur** via `rapport-reprise-2026-11-03.html` (racine du projet). `../recetteDeCuisineOld/` reste la référence.

**État de Old au 2026-11-02** : dernier commit poussé `c85104f` (22/10). Jalon du 23/10 (publication des recettes + conflits 409) **non commité** : 46 fichiers. Dernière suite complète : 252 tests OK le 23/10 11:34 (`/tmp/opencode/recette-conflicts-final-tests.log`), code inchangé depuis (seuls `docs/` modifiés après).

## Tâches ouvertes (ordre conseillé)
1. [F06 — conflits prévisibles en 409](F06-conflits-409.md) : tâche interrompue le 23/10, à vérifier/clore, puis commit du jalon.
2. [Suite de l'audit API](audit-restant.md) : F05 (comptes) à arbitrer, puis F01, F07/F08, F09, F02.

## V2 — points ouverts (2026-11-03, après reprise)
- Vérifié le 03/11 : compilation OK ; guide `-Pguide` 25 erreurs de compilation (23 images, 2 publication/contenu imbriqué) ; tests lancés hors 8 classes non compilables : 171, 167 OK, 4 échecs attendus (`ApiControllersTest`) ; scénario HTTP sur PostgreSQL 67/67. `pom.xml` restauré (aucune exclusion permanente).
- À faire, détaillé dans le rapport (partie B) : B1 contenu imbriqué ignoré dans les DTO d'écriture de Recette · B2 gel après publication et archivage au DELETE · B3 suppression d'un compte avec recettes → 500 (vérifié ; F05 comptes) · B4 module image · B5 associations (avis/tags par recette, F07, F08) · B6 open-in-view · B7 VS Code écrase `target/classes` (prouvé) · B8 répétition des contrôleurs · B9 F01/F09/F02 + avertissements.
- Non repris et encore vides : `RecettePublication`, `RecetteContenuUpdater`, `AbstractRecipeElementService`, `ImgService(Impl)`, `ImgController`, stockage/sanitizer d'image.
- `ImgModificationDto` ne porte pas `isProprietaireCoherent()` contrairement à `ImgEcritureDto` : décision utilisateur ouverte (à traiter avec B4).

## Réflexions en cours / idées notées
- Images (2026-11-03) : réflexion métier à reprendre, car le principe a changé. Les anciennes règles détaillées de `choix/images.md` sont à revérifier avant reprise. Idée exprimée : `isUtilisee` indique si une recette ou une personne référence l'image ; supprimer seulement si faux. Lien avec archivage à redéfinir.
- Architecture (discussion OpenCode, 03/11) : l'utilisateur voit une utilité aux interfaces de service pour poser les opérations attendues pendant la conception des controllers ; le contrat doit aussi préciser les règles métier. Aucun changement d'architecture décidé. Le regroupement `associations/` et l'idée de le renommer `_associations` restent discutés, sans décision.
- Compteur public agrégé de vues souhaité, non fait (la consultation stocke seulement la dernière vue).
