# Audit API — points restants

Source : `docs/audit-api-securite-2026-10-21.md` (lire seulement la section du point traité). Ordre proposé par l'audit : F03 → F04/F05/F06 → F01 → F07/F08 → F09 ; F02 avant si exposé à des inconnus. Accord utilisateur avant chaque correction.

| Point | Sujet | État au 2026-11-02 |
|---|---|---|
| F03 | Références `null` en PATCH | Fait (commit `c85104f`) |
| F04 | Image utilisée pas forcément publique | Fait (`c85104f`) |
| F05 | Politique de suppression | Recettes faites (non commité : brouillon supprimé physiquement, publiée → ARCHIVE). **Comptes : à arbitrer** |
| F06 | Conflits prévisibles en 500 | En cours, voir [F06](F06-conflits-409.md) |
| F01 | Ancien formulaire écrase un ajout récent | À faire (version d'agrégat à l'écriture) |
| F07 | Aucune route n'enregistre une consultation | À faire (règle métier à définir) |
| F08 | Retrait d'un favori bloqué si recette devenue privée | À faire (règle à arbitrer) |
| F09 | 401 sans `WWW-Authenticate: Bearer` | À faire |
| F02 | Limites anti-abus (débit, tailles, quotas) | À faire si exposé ; TP → probablement minimal |

Audit statique plus ancien : `docs/audit-statique-2026-10-20.md` (A01…, R01…), recoupe en partie ; non suivi point par point.
