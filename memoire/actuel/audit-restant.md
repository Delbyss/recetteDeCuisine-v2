# Points encore ouverts au 2026-11-10

Voir [F06-conflits-409.md](F06-conflits-409.md) : l’ancienne revue du diff Old est caduque ; la validation complète de la concurrence V2 reste ouverte.

| Point | État |
|---|---|
| F01 — ancien formulaire | Corrigé seulement si le client renvoie sa version ; sans version, aucune protection. |
| F06 — conflits concurrents | Course de cinq avis : 1×201, 4×409 ; reste à valider sur PostgreSQL les autres écritures recette V2. Scénario HTTP 372/372 et `auth.sh` 35/35 le 2026-11-10 (Claude, schéma dédié) ; les courses concurrentes ne sont pas couvertes. |
| F08 — activité après masquage | Retrait d’un favori permis après masquage (`FavoriServiceImpl.retirer`, `2fcafcf`), non validé HTTP ; avis/commentaires et accès à la recette restent à arbitrer. |
| F09 — challenge Bearer | À arbitrer. |
| F02 — anti-abus | Pas de rate limiting pour ce TP ; réexaminer d’autres limites selon l’exposition future. |
| PUT d’une recette figée | Le code répond 409 si les listes sont envoyées, même identiques ; arbitrage utilisateur encore ouvert. |
| Avis/commentaires | N+1 suspecté mais non mesuré ; `EntityGraph` proposé, pas validé et absent des repositories vérifiés. `?charger=[...]` reste une discussion. |
| open-in-view | À vérifier. |
| Chemin d'erreur des éléments de liste | Une erreur sur un élément de `List<String>` sort en `field: "tags[1].<list element>"` (nom interne d'Hibernate) au lieu de `tags[1]`. Le front ne pourra pas le relier au champ ; `scenario.sh` attend aujourd'hui ce nom brut. À corriger dans `GlobalExceptionHandler` (et le test) avant le helper Hey API `errors` → formulaire. Vu dans les traces de GPT le 2026-11-10. |

Fichiers temporaires (scratchpads Claude, `/tmp/opencode/recette-*`) nettoyés avec autorisation le 2026-11-10 ; aucun schéma de test résiduel en base (seul `public`). Les recommandations d’audit ne valent pas décisions utilisateur. Vérifier le code avant toute reprise.
