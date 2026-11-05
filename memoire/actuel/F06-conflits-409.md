# F06 — Conflits 409 et vérification de concurrence V2

L’ancienne demande de reprise du diff Old est caduque : le code a depuis été réécrit et le gestionnaire V2 reconnaît les contraintes connues et les verrous. Ne pas reprendre l’audit de l’ancien diff.

## État au 2026-11-04
- `5fab064` réécrit `GlobalExceptionHandler` : contraintes SQL métier connues et verrous reconnus en 409 ; SQL inconnue en 500.
- La vérification de concurrence des opérations recette V2 sur PostgreSQL reste ouverte. Les tests de concurrence précédents ne remplacent pas cette validation.
- Le refresh a été vérifié séparément sur PostgreSQL : deux demandes simultanées donnent 200/401, puis le jeton renouvelé est refusé après révocation de famille.

Voir aussi [ERR-07](../choix/erreurs.md) et [PUB-11](../choix/publication-concurrence.md). Ne pas déclarer toute la vérification F06 close avant le contrôle V2 restant.
