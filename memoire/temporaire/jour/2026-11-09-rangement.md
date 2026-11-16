# Rangement du 2026-11-09

- Choix mis à jour : OUT-24 (moteur v8, getters seuls, interfaces/génériques), DTO-10/27/28 (règles de listes et propagation de `@Valid`), DTO-29 (`@NotNull` + `@Size` avec minimum explicite + `@Pattern` sur les textes obligatoires concernés).
- Choix ajoutés : jeu d'essai par services (OUT-30), migration springdoc 3.1.1 (OUT-31), normalisation JSON (API-22), operationId stables (API-23), formats de réponse (API-24), menu Nuxt (FRONT-05).
- Préférence ajoutée : « code mort » = code remplacé et inutile; code inutilisé potentiellement utile n'est pas mort.
- État actif actualisé : démarrage front/OpenAPI, erreur ProblemDetail non encore documentée, F06 toujours ouverte.
- Copieur : 49 tests rapportés après les derniers correctifs; scénario HTTP 198/198 rapporté plus tôt le 09/11, pas après ces correctifs. CAS-COPIEUR consigne les 16 cas futurs et l'entretien à reprendre.
- Tâches closes : propagation des contraintes de listes et de tags; prise en compte des règles de getters sans champ et des interfaces; ajout de `@Valid` à chaque niveau nécessaire.
- Temporaires de session ajoutés aux notes d'outils; existence non revérifiée, aucun nettoyage effectué.
- Aucun brouillon de plus de 7 jours supprimé; aucun nettoyage de temporaire effectué.
- Aucun commit du 09/11 observé; changements mémorisés comme non commités.
- Fichiers modifiés : `preferences.md`, `actuel/INDEX.md`, `actuel/frontend.md`, `actuel/audit-restant.md`, `actuel/F06-conflits-409.md`, `choix/INDEX.md`, `choix/api-contrats.md`, `choix/dto-validation.md`, `choix/frontend.md`, `choix/outillage.md`, `temporaire/INDEX.md`, `temporaire/notes/outils.md`, ce rapport.
- Tâches ouvertes : documenter ou non `ProblemDetail`/`InputError` dans OpenAPI; retirer la branche morte et commentaire relatifs à POST `/tags/`; Hey API/Zod non installés.
- Incertitudes : serveur local 8080 et dossiers temporaires non revérifiés; alertes npm et écart de pipette du front non réexaminés. Déplacer `api/config/json/` vers `api/json/` est seulement une proposition.
