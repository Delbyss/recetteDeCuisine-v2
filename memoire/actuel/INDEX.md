# Actuel — objectif et travail en cours

**Objectif** : terminer le TP recettes proprement. L'attention est actuellement revenue au client front Nuxt ; voir [frontend.md](frontend.md).

## État au 2026-11-09
- Backend : modifications du 09/11 non commitées. Jeu d'essai en place; springdoc 3.1.1; nettoyage/validation des textes; règles des listes et des tags propagées par le copieur; operationId et formats de réponse OpenAPI améliorés.
- Vérifications rapportées : scénarios HTTP 198/198 lors des changements de listes et tags; après les trois correctifs de revue du copieur, 49 tests du copieur réussis. Le scénario HTTP n'est pas rapporté relancé après ces trois correctifs.
- Copieur : lire [CAS-COPIEUR.md](../../back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/utils/copiecontraintes/CAS-COPIEUR.md) avant de le reprendre. Les cas A–P restent documentés pour plus tard; l'extraction du copieur en bibliothèque Git distincte est envisagée, pas faite.
- Front : `app.vue` contient `UApp`, `TemplateMenu` et `NuxtPage`; le menu montre le logo et un bouton de thème temporaire. Hey API a été testé dans un scratchpad, mais n'est pas installé dans le front.

## Tâches ouvertes
- Front : choisir et intégrer le client généré depuis OpenAPI; Hey API/Zod restent à évaluer. Le front doit consommer les routes et les operationId stables.
- OpenAPI : décider si les réponses d'erreur `ProblemDetail`/`InputError` seront documentées. Le format existe au runtime, mais n'est pas ajouté aux opérations dans la doc.
- OpenAPI : retirer la branche morte documentant `POST /tags/` et corriger le commentaire périmé dans `RecetteContenuDto`.
- F06 : vérifier complètement la concurrence des écritures recette V2 sur PostgreSQL ; voir [F06](F06-conflits-409.md).
- PUT d'une recette figée avec listes identiques : comportement 409 implémenté, arbitrage ouvert.
- N+1 avis/commentaires non mesuré; F08 pour activités sur recette masquée; F09 challenge Bearer/open-in-view/docs; voir [audit restant](audit-restant.md).
- Front : primary/secondary/neutral de `app.config.ts` restent green/slate au lieu de terracotta/olive/taupe; décider si les aligner. Revalider aussi le proxy de développement (OUT-29).
- Temporaires de sessions : voir [outils](../temporaire/notes/outils.md); ne pas nettoyer sans accord.

## À revérifier
- L'état courant du serveur local sur 8080 n'a pas été revérifié pendant ce rangement.
- Les vulnérabilités et scripts d'installation npm rapportés, la pipette de couleur et l'existence des dossiers temporaires ne sont pas revérifiés.

## Réflexions en cours
- Architecture backend (03/11) : interfaces de service et regroupement `associations/` ou `_associations` encore ouverts.
