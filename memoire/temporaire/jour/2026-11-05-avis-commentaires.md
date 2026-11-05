# 2026-11-05 — Avis, commentaires, consultations privées, tri, archive

Décisions de l'utilisateur :
- Avis = note (étoiles) + texte facultatif ; routes sous la recette (l'avis meurt avec elle) : `/recettes/{id}/avis/{personneId}/`. Modifiable ET supprimable par son auteur. Pas sur sa propre recette.
- Commentaire = nouvelle classe, messages libres : plusieurs par personne, l'auteur de la recette peut commenter, datés, supprimables (le sien), jamais modifiables. Suppression = booléen `supprime` (le site affiche « commentaire supprimé » à sa place).
- Supprimer une recette notée ou la passer en privé : permis (le gel empêche seulement de tricher en modifiant).
- `archive` inutile (ancien soft delete) : retiré de partout (EtatRecette.ARCHIVE et Personne.archive).
- Consultations : privées, chacun ne voit que les siennes.
- Tri : seulement sur ce que le DTO renvoie (idée de l'utilisateur), automatique, pas de liste à maintenir.
- Filtres/recherche : mis de côté (pas de recherche dans le texte, trop poussé pour le TP).

Fait :
- Avis : champ `commentaire` → `texte`, `dateCommentaire` → `dateAvis` (@PrePersist/@PreUpdate) ; DTO d'écriture sans personneId/recetteId ; `AvisService.donner(recetteId, avis)` et `findByRecette` (recette visible via RecetteService.getById, sinon 404).
- Commentaire : entité (`texte` null seulement si supprimé, @AssertTrue), repository, service (`publier`, `supprimer`, deleteById = suppression douce), DTO lecture/écriture, mapper, contrôleur sans CrudControllerSupport (pas de modification).
- Recette : `nombreAvis`, `noteMoyenne` (@Formula, arrondi 1 décimale, null sans avis), liste `commentaires` (cascade REMOVE).
- Consultations : requêtes filtrées sur `c.personne.id = :moi`.
- Tri : `CrudControllerSupport.triSurDto(pageable, dto, entite)` ; `list()` l'applique seul (classes lues par GenericTypeResolver) ; Recette (résumé), Avis, Commentaire, Img branchés à la main.
- Scénario : 160 OK, 0 KO, aucune « Erreur inattendue ». Lancé dans un schéma PostgreSQL `scenario` à part (l'appli de l'utilisateur tournait sur 8080).

Constat : sans paramètre de tri, `sort=inexistant` donnait 500 et `sort=auteur.motDePasse` 200 (fuite par l'ordre) ; corrigé (400).

## Suite : audit de sécurité et d'usage (commit 1845deb puis corrections)

Sondes (script temporaire `sondes.sh` du scratchpad) : affectation de champs, jetons, entrées limites, concurrence, CORS, slash final.
Décisions de l'utilisateur et corrections :
- Verrou de version : il ne servait à rien (`version` en READ_ONLY, donc ignorée). Maintenant renvoyée par le front, comparée en PUT/PATCH : 409.
- Changer de mail ou de mot de passe : 501 « pas disponible » (nouvelle `NotImplementedException`, route `PUT /personnes/{id}/mot-de-passe/`).
- Pseudo unique (contrainte SQL + contrôle sans casse).
- Limites des listes (ingrédients, étapes, ustensiles, tags) ; pages de 100 au plus.
- Délai de 2 s sur login raté essayé puis retiré (contourné par des essais en parallèle ; pas utile pour le TP).
- Champs JSON inconnus : ignorés (pratique la plus répandue, défaut de Spring) ; pas de changement.
- Favori séparé de Consultation (entité `Favori`, sa propre recette permise) ; Consultation = vues seulement, lecture seule.
- `?auteurId=` sur la liste des recettes ; `auteurPseudo`/`auteurImgId` dans résumé et détail (@EntityGraph : une requête).
Scénario : 189 OK, 0 KO.
Reste : CORS ou proxy Vite au moment du front.
