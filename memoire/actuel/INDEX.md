# Actuel — objectif et travail en cours

**Objectif** : terminer le TP backend recettes proprement, sans sur-industrialisation. Le front est hors périmètre pour l’instant.

## État au 2026-11-04
- `a80a39c` : droits d’accès, recette complète, gel du contenu dès le premier avis, et module image.
- `5fab064` : ménage du code/API/tests et réécriture du gestionnaire d’erreurs.
- Travail non commité : enregistrement des vues par `POST /recettes/{id}/vue/` et compteur `nombreVues` calculé. Vérifié dans la session du jour (scénario 125/125).
- Le diff de travail et le contenu des deux commits ont été vérifiés le 04/11. La doc `docs/` est ancienne et ne décrit plus les routes actuelles ; Swagger est la référence API mentionnée dans la session.

## Tâches ouvertes
- Travail ouvert : les vues sont codées et validées, mais non commitées. Décider du commit.
- F06 : l’ancienne vérification du diff Old est caduque ; la réécriture 409 V2 est en place. Validation concurrence V2 des recettes encore ouverte, voir [F06](F06-conflits-409.md).
- Restent à arbitrer/vérifier F01 (formulaire ancien), F08 (retrait d’activité sur recette masquée), F09 (challenge Bearer), F02 (anti-abus), open-in-view, et une éventuelle mise à jour de `docs/` périmée. Détails dans [audit-restant.md](audit-restant.md).
- Le scratchpad de travail existe ; son nettoyage attend un accord explicite.

## Réflexions en cours
- Architecture (discussion du 03/11) : l’utilisateur voit un intérêt aux interfaces de service pour poser les opérations attendues et leurs règles métier avant les contrôleurs. Aucun changement décidé ; regroupement `associations/` ou renommage `_associations` toujours ouvert.
