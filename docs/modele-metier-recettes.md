# Modèle métier — V2

État relu le 10 novembre 2026. Entités dans `persistance/entities/`, enums dans `persistance/enums/`. Ce document remplace les propositions initiales d'octobre ; l'historique reste dans Git et les décisions du projet.

## Entités

| Entité | Rôle et identité |
|---|---|
| Personne | Compte/profil, ID Long ; pseudo unique sans casse, mail normalisé unique, mot de passe haché |
| Recette | ID Long, un auteur, image facultative, champs métier, état PUBLIC/PRIVE |
| Ingredient | ID Long, une recette, texte |
| Etape | ID Long, une recette, texte, ordre unique dans cette recette |
| Ustensile | ID Long, une recette, texte |
| Tag | ID Long, nom normalisé unique |
| RecetteTag | Clé `(recette, tag)` |
| Avis | Clé `(personne, recette)`, étoiles 1–5, texte facultatif, dernière date d'avis |
| Commentaire | ID Long, auteur/recette, texte, date, suppression logique |
| Consultation | Clé `(personne, recette)`, dernière vue |
| Favori | Clé `(personne, recette)`, indépendant des vues |
| Img | ID Long, rôle STANDARD/PERSONNELLE, propriétaire éventuel, format, clé disque interne, date |

Les associations portent des FK explicites ; aucune table de profil séparée ni ManyToMany implicite. Voir [clés composées](cles-composees.md).

## Recette

- Titre : 3–150 caractères, une ligne non vide après nettoyage.
- Catégorie obligatoire (enum), état obligatoire sans valeur par défaut.
- Portions : 1–1000 ; durées facultatives : 0–10080 minutes chacune.
- Description : au plus 5000 caractères ; conseils : au plus 3000.
- Listes éventuellement vides : 50 ingrédients, 50 étapes, 30 ustensiles, 10 noms de tags au plus en entrée.
- Étapes : ordre 1–1000, unique par recette. Chaque liste fournie est remplacée, sans fusion des ID.
- `datePublication` : première publication, fixée côté serveur et conservée.
- Contenu figé tant qu'au moins un avis existe ; commentaire/favori/vue ne figent pas.
- `nombreAvis`, `noteMoyenne` (une décimale, null sans avis) et `nombreVues` sont calculés en SQL.

Une vue compte une personne différente, pas chaque visite ; un POST répété actualise la date. L'auteur ne compte pas une vue de sa propre recette. Les favoris ne créent pas de vue.

## Images et suppressions

Profil et recette peuvent ne pas avoir d'image. STANDARD sans propriétaire ; PERSONNELLE appartenant au compte ayant envoyé le fichier. Visibilité dérivée des usages ; `utilisee` calculé pour interdire une suppression encore référencée.

Pas d'archivage de Personne/Img ni d'état ARCHIVE de recette. DELETE recette physique, avec enfants et activités ; les ressources partagées (compte, image) restent. Tags inutilisés purgés. DELETE commentaire efface le texte et garde la ligne. Suppression de compte non exposée.

Les données de démonstration sont chargées au démarrage si activées et si la base est vide ; les images STANDARD proviennent des ressources. Cela n'est pas un jeu de tests isolé.

## Limites de preuve

Les règles ci-dessus sont celles du code actuel, pas une garantie de couverture complète. La concurrence des écritures et les compensations fichiers/SQL nécessitent des tests dédiés. Voir [API](api.md), [images](images.md) et [tests](tests.md).
