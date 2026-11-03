# F06 — conflits prévisibles en 409 (tâche interrompue)

Audit : `docs/audit-api-securite-2026-10-21.md#f06`. Le « problème n°4 » cité par l'utilisateur le 23/10 = F06 (ordre de traitement de la session du 22/10 : n°1 F03, n°2 F04, n°3 F05, n°4 F06) — déduction, à confirmer d'un mot.

## Fait (non commité, d'après la session du 23/10 et les logs)
- Doublons simultanés d'avis, consultations, liens tags → une création + 409, sans écrasement.
- Ordre d'étape occupé vérifié en POST, PATCH, PUT et déplacement ; requêtes de contrôle empêchées de flusher l'entité partiellement modifiée.
- `KnownConflict` centralise messages et contraintes SQL reconnues (dont PK PostgreSQL des associations). Conflits version/verrou (directs ou au commit) → 409 ; SQL inconnues → 500. Pas d'upsert ni de retry automatique.
- Tests : 41 ciblés OK, puis suite complète 252 OK (log du 23/10 11:34). Code non modifié depuis ; seuls `docs/api.md`, `docs/erreurs-api.md`, l'audit ont été retouchés après.

## Reste à faire
- Relire le diff (`git diff`, fichiers non suivis : `KnownConflict`, `RecettePublication`, `AbstractRecipeElementService`, `ApiConflictsTest`, `RecettePublicationApiTest`) et la cohérence des docs retouchées (lignes vides parasites visibles dans `docs/erreurs-api.md`/audit).
- Confirmer avec l'utilisateur que F06 est clos, puis commit (+ push sur demande).
- PostgreSQL réel jamais testé (tests en H2).
