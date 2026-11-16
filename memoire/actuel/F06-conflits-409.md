# F06 — Conflits 409 et vérification de concurrence V2

L’ancienne demande de reprise du diff Old est caduque : le code a depuis été réécrit et le gestionnaire V2 reconnaît les contraintes connues et les verrous. Ne pas reprendre l’audit de l’ancien diff.

## État actualisé au 2026-11-09 (faits antérieurs datés ci-dessous)
- `5fab064` réécrit `GlobalExceptionHandler` : contraintes SQL métier connues et verrous reconnus en 409 ; SQL inconnue en 500.
- Le scénario `1845deb` est rapporté 160/160 ; `2fcafcf`/`41b3196`, 189/189. Un scénario 198/198 a été rapporté le 05/11 avant restauration de quatre méthodes communes; `process-classes` a ensuite réussi.
- Un test concurrent de cinq avis a donné 1×201 et 4×409. C’est un résultat partiel, pas une validation complète des écritures recette V2 sur PostgreSQL.
- Le refresh a été vérifié séparément sur PostgreSQL : deux demandes simultanées donnent 200/401, puis le jeton renouvelé est refusé après révocation de famille.
- Le 09/11, plusieurs scénarios HTTP 198/198 sont rapportés après les changements de listes et de tags. Les trois correctifs suivants du copieur sont vérifiés par 49 tests du copieur; aucun nouveau scénario HTTP n'est rapporté après eux. Cela ne couvre pas la concurrence générale des écritures recette V2.
- Le second audit avait ajouté un upsert PostgreSQL pour les vues, non commité au dernier constat de cette décision; ce résultat ne clôt pas F06.

Voir aussi [ERR-07](../choix/erreurs.md) et [PUB-11](../choix/publication-concurrence.md). Ne pas déclarer toute la vérification F06 close avant le contrôle V2 restant.
