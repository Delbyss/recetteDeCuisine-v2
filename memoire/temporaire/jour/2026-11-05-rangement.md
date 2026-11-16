# Rangement mémoire — 2026-11-05

## Fichiers modifiés
- `actuel/INDEX.md`, `actuel/audit-restant.md`, `actuel/F06-conflits-409.md`
- `choix/INDEX.md`, `api-contrats.md`, `erreurs.md`, `modele-jpa.md`, `modele-jpa-recap.md`, `publication-concurrence.md`, `securite-auth.md`, `services-repositories.md`, `outillage.md`
- `preferences.md`, `temporaire/notes/outils.md`, `temporaire/jour/2026-11-05-avis-commentaires.md`
- Ce rapport.

## Choix intégrés
- API-17–21, MOD-16–18, PUB-13/14, ERR-12, SVC-14/15, OUT-28/29 ; choix antérieurs corrigés en API-07/14/16, MOD-13/14/15, PUB-05/07/10/12/13, SVC-10/13, ERR-04/08/11 et SEC-06/19/20/22/23/24/27.
- Préférence ajoutée : préserver les méthodes du socle commun contre une suppression fondée sur l’apparente inutilité.

## État
- Version initiale du signal de vue (commit `1845deb`) répond 204 ; l’upsert et la réponse 200, même simultanée, restent dans le second audit non commité. Scénarios 160/160 et 189/189 rapportés sur commits ; 198/198 précède la restauration des méthodes communes. `process-classes` a réussi ensuite, scénario non relancé.
- Nettoyage de l’ancien scratchpad fermé. Le nouveau scratchpad reste à nettoyer après accord ; état du schéma `scenario` incertain.
- F01 est couvert seulement si le client envoie sa version. Restent F06 concurrence V2, PUT des listes identiques sur recette figée, F08 partiel, F09, open-in-view, N+1 potentiel et décision sur `docs/`.

## Doutes et limites
- Le second audit est non commité ; ne pas présenter ses résultats comme état commité ou validation totale. Seul `process-classes` a été relancé après restauration.
- Le pseudo est contrôlé sans casse côté service ; la contrainte SQL garantit une unicité exacte seulement. Configuration proxy Vite à faire et à vérifier avec l’origine ; aucun réglage de bind local confirmé.
