# Rangement mémoire — 2026-11-04

## Fichiers
- `actuel/INDEX.md`, `actuel/audit-restant.md`, `actuel/F06-conflits-409.md` ; réflexion d’architecture conservée.
- `choix/INDEX.md` ; fiches `api-contrats.md`, `erreurs.md`, `images.md`, `modele-jpa.md`, `outillage.md`, `publication-concurrence.md`, `securite-auth.md`, `services-repositories.md`.
- `temporaire/INDEX.md`, `temporaire/notes/outils.md`, ce rapport. `droits-v2.md`, déjà modifié par l’utilisateur, a été relu et préservé.

## Choix actualisés
- SVC-12/13 : droits visibles dans les requêtes repository et propriétaires contrôlés dans le service ; tags normalisés et filtrés par visibilité des recettes.
- API-15/16 et PUB-13 : remplacement complet des collections, vues signalées par le client, gel au premier avis.
- IMG-22 à 26 : cache privé une heure, galerie réutilisable, pas de route de remplacement, visibilité distincte de `utilisee`, `archive` retiré et date conservée.
- ERR-11 : gestionnaire réécrit, causes reconnues, exceptions scellées ; OUT-25/27 : rangement auth/access et scénario HTTP V2.
- Les anciens choix SVC/IMG/SEC/API/PUB incompatibles sont marqués remplacés ou différés ; les statuts de l’index sont synchronisés aux fiches.

## État et doutes
- `a80a39c` et `5fab064` sont pris en compte. F06 : l’ancienne revue du diff Old est caduque, les 409 ont été réimplémentés ; concurrence des écritures recette V2 sur PostgreSQL encore à vérifier. Le refresh PostgreSQL a été testé séparément.
- Ouverts : commit des vues ; F01/F08/F09/F02 ; open-in-view ; mise à jour éventuelle de `docs/` ; nettoyage du scratchpad après accord.
- Scénario 125/125 et copieur 39/39 sont rapportés dans la discussion du 04/11, non relancés pendant le rangement.
