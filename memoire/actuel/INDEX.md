# Actuel — objectif et travail en cours

**Objectif** : terminer le TP backend recettes proprement (pas de sur-industrialisation). Front vide, hors périmètre pour l'instant.

**Refonte V2 (2026-11-02)** : l'utilisateur recode controllers, services et sécurité dans ce dossier ; l'ancien code est dans `../recetteDeCuisineOld/` (voir `CLAUDE.md`). Les tâches ci-dessous concernent Old et servent de liste de contrôles à ne pas oublier.

**État de Old au 2026-11-02** : dernier commit poussé `c85104f` (22/10). Jalon du 23/10 (publication des recettes + conflits 409) **non commité** : 46 fichiers. Dernière suite complète : 252 tests OK le 23/10 11:34 (`/tmp/opencode/recette-conflicts-final-tests.log`), code inchangé depuis (seuls `docs/` modifiés après).

## Tâches ouvertes (ordre conseillé)
1. [F06 — conflits prévisibles en 409](F06-conflits-409.md) : tâche interrompue le 23/10, à vérifier/clore, puis commit du jalon.
2. [Suite de l'audit API](audit-restant.md) : F05 (comptes) à arbitrer, puis F01, F07/F08, F09, F02.

## V2 — points ouverts (2026-11-03)
- Guide des oublis : `sh mvnw test -Pguide` (tests de Old rattachés aux packages V2). Manques principaux : permissions (`checkRead/checkWrite/checkCreate`), JWT (`createToken`, `RejectedRefreshToken`), constantes d'erreur, requêtes de repositories.
- `ImgModificationDto` : pas de règle `isProprietaireCoherent()` (présente dans `ImgEcritureDto`) alors qu'un PATCH peut changer `role`/`proprietaireId` ; à décider par l'utilisateur.

- Tests du guide adaptés le 2026-11-03 : suppression de `DefaultImageProvider` (fixture STANDARD créée en direct) et rangement de `auth/` (imports) ; restent 170 erreurs = vrais oublis.

## Réflexions en cours / idées notées
- Catégories (2026-11-03) : enum simple à 8 codes ; libellés/icônes côté front. Route `GET /categories/` (codes seuls) optionnelle (voir MOD-02).
- Images (2026-11-03, à garder en tête, pas à coder maintenant) : le service Img aura `isUtilisee` (image référencée par une recette ou une personne) ; la suppression n'est permise que si elle renvoie false.
- Images : référence conservée après archivage d'une recette, bloque la suppression de l'image — purge/bibliothèque différées (voir `choix/images.md`).
- Compteur public agrégé de vues souhaité, non fait (la consultation stocke seulement la dernière vue).
