# Récapitulatif des entités

Résumé de l’état actuel, mis à jour le 2026-11-05. Les règles détaillées et leurs raisons figurent dans [modele-jpa.md](modele-jpa.md), [publication-concurrence.md](publication-concurrence.md) et [images.md](images.md). Les anciens détails de la première version ne sont plus une référence au code courant.

## Entités et associations

- `Personne` porte son profil ; le service contrôle l’unicité du pseudo sans casse et la base impose une contrainte d’unicité exacte. Le second audit retire les espaces extérieurs avant le contrôle.
- `Recette` contient les enfants `Ingredient`, `Etape`, `Ustensile` et des `Commentaire` distincts des `Avis`.
- `RecetteTag`, `Avis`, `Consultation` et `Favori` sont des associations explicites à clés composées. `Consultation` ne représente que les vues ; `Favori` est indépendant.
- `EtatRecette` ne contient que `PUBLIC` et `PRIVE`. `Personne.archive` et l’état `ARCHIVE` ont été retirés.
- Les avis ont une note, un texte facultatif et une date de serveur. Ils peuvent être modifiés/supprimés par leur auteur. Les commentaires ne sont pas modifiables ; leur suppression efface le texte et conserve la ligne marquée supprimée.

## Règles structurantes

- Les recettes publiques sont lisibles par tous ; une recette privée par son auteur. Les consultations et favoris sont privés selon leur contrat API.
- Une recette est gelée tant qu’elle a au moins un avis ; supprimer le dernier avis la déverrouille. Suppression et passage en privé restent possibles même si elle a des avis.
- Les dates métier sont produites par le serveur en `Instant`. La date de publication de recette reste distincte des dates d’avis, commentaires et vues.
- Les entités simples ont des IDs `Long`; les associations utilisent `EmbeddedId` avec deux FK. Le résumé de clés et ses limites sont dans [MOD-06](modele-jpa.md).
- Les références d’images sont réutilisables ; voir [images.md](images.md) pour visibilité, rôle et suppression.

## Bornes conservées

Les bornes métier initiales et les longueurs de colonnes sont détaillées dans MOD-11 et dans le code des entités. Les limites des collections HTTP sont dans [API-21](api-contrats.md). Les détails de première version qui contredisent ces choix (notamment archives et favoris portés par Consultation) ont été retirés de ce récapitulatif.
