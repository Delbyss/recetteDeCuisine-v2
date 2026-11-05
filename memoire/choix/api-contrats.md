# Contrats API (API)

Forme des opérations, des réponses et des collections.
Swagger décrit les routes actuelles ; `docs/` provient de Old et peut être périmée. Visibilité et publication sont référencées dans leurs domaines.

### API-01 — Routes versionnées avec slash final
- Statut : actif
- Source : 2026-10-14–16 (session [01-2026-10-12.md, l. 1928](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1928)) ; commit `668e08c` ; doc [docs/api.md#routes--slash-final-dans-la-convention-du-projet](../../docs/api.md#routes--slash-final-dans-la-convention-du-projet)
- Choix : Utiliser le préfixe /api/v1 et terminer les routes par un slash, y compris les chemins d’associations avec deux composantes.
- Pourquoi : Convention utilisateur confirmée à partir de ses exemples ; ce n’est pas présenté comme une obligation REST universelle.

### API-02 — CRUD commun et PUT/PATCH distincts
- Statut : actif
- Source : 2026-10-14–16 (session [01-2026-10-12.md, l. 1918](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1918)) ; commit `668e08c` ; doc [docs/api.md#routes--slash-final-dans-la-convention-du-projet](../../docs/api.md#routes--slash-final-dans-la-convention-du-projet)
- Choix : Conserver des contrôleurs simples déléguant aux supports communs. Offrir PUT pour remplacement et PATCH pour modification partielle ; statuts et exceptions sont définis par le contrat, dont POST 201 et DELETE 204.
- Pourquoi : L’utilisateur demande les deux verbes et la structure des exemples, avec mutualisation des opérations.
- Code : `CrudControllerSupport` (`controllers.commons`).

### API-03 — Ancien PATCH ignorant les nulls
- Statut : remplacé par API-04
- Source : 2026-10-14–16 (session [01-2026-10-12.md, l. 1928](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1928)) ; commit `668e08c` ; doc [docs/api.md#dto-par-contrat-dopération](../../docs/api.md#dto-par-contrat-dopération)
- Choix : Le PATCH minimal initial ignorait absence et null de la même manière ; il ne permettait pas d’effacer un champ facultatif.
- Pourquoi : Étape minimale acceptée avec évolution explicitement demandée pour plus tard.

### API-04 — PATCH distingue absent et null en application/json
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 1092](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1092)) ; commit `de68762` ; doc [docs/api.md#dto-par-contrat-dopération](../../docs/api.md#dto-par-contrat-dopération)
- Choix : Champ absent : inchangé ; null explicite : effacement si permis, sinon 400. Conserver application/json, sans annoncer JSON Merge Patch. PUT efface les facultatifs omis ; les inconnus suivent Jackson, actuellement ignorés.
- Pourquoi : L’utilisateur exige la distinction présence/valeur et valide le traitement obtenu.

### API-05 — Validation des champs présents avant chargement
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 1115](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1115)) ; commit `de68762` ; doc [docs/dto-mappers.md](../../docs/dto-mappers.md)
- Choix : Désérialiser et valider le payload PATCH présent avant tout service, puis charger une seule fois, initialiser le DTO depuis l’entité, appliquer le JSON et mapper les nulls éditables. Pas de existsById puis chargement.
- Pourquoi : L’utilisateur demande de rejeter les valeurs invalides avant l’accès à la base pour éviter du travail inutile.
- Code : `PatchSupport` (`controllers.commons`).

### API-06 — Pas de validation complète finale du PATCH
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 1136](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1136)) ; commit `de68762` ; doc [docs/api.md#dto-par-contrat-dopération](../../docs/api.md#dto-par-contrat-dopération)
- Choix : Ne pas ajouter de seconde validation générale du DTO/entité assemblé. Les contrôles avancés explicites restent dans les contrôleurs ; les droits et le gel relèvent séparément des services.
- Pourquoi : L’utilisateur juge la revalidation redondante et refuse de l’ajouter systématiquement.
- Écarté : Charger d’abord puis valider seulement le DTO complet, ou revalider tout après fusion — refusés au profit de la validation des présents avant chargement.

### API-07 — Identité d’association imposée par le chemin
- Statut : actif
- Source : 2026-10-14–16 (session [01-2026-10-12.md, l. 1936](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1936)) ; commit `de68762` ; doc [docs/api.md#routes--slash-final-dans-la-convention-du-projet](../../docs/api.md#routes--slash-final-dans-la-convention-du-projet)
- Choix : Conserver les deux FK comme identité ; les composantes fournies en PUT/PATCH doivent correspondre au chemin et ne peuvent être nulles. Leur absence est permise en PATCH. Consultation.favori refuse null mais accepte false.
- Pourquoi : Une mise à jour ne doit pas changer l’identité de la ligne ; le booléen primitif ne représente pas null.

### API-08 — Liste légère et détail complet de recette
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 2157](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L2157)) ; commit `c85104f` ; doc [docs/api.md#recette-complète-et-tableaux-déléments](../../docs/api.md#recette-complète-et-tableaux-déléments)
- Choix : Utiliser RecetteResumeDto pour les listes, RecetteLectureDto avec ingrédients/étapes/ustensiles pour le détail et les réponses d’écriture. Ne pas ajouter de nouvelles routes imbriquées ni de liens de navigation dans les réponses.
- Pourquoi : Ces éléments font partie de la recette et sont généralement affichés ensemble ; éviter de multiplier les requêtes et garder la liste légère.
- Écarté : Recette avec liens seuls, nouvelles collections recettes/{id}/ingredients et double URL individuelle imbriquée — pistes discutées, non retenues pour le besoin actuel.

### API-09 — Écriture groupée sans supprimer les routes individuelles
- Statut : remplacé par API-15
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 2183](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L2183)) ; commit `c85104f` ; doc [docs/api.md#recette-complète-et-tableaux-déléments](../../docs/api.md#recette-complète-et-tableaux-déléments)
- Choix : Accepter les enfants imbriqués dans POST/PUT/PATCH recette, dans une transaction, et conserver les routes individuelles existantes pour les éditions ciblées.
- Pourquoi : L’utilisateur veut simplifier le front tout en permettant de gérer un élément seul si la recette lui appartient.
- Code : `RecetteContenuUpdater` (`service`).

### API-10 — Tableaux fournis comme collections complètes
- Statut : remplacé par API-15
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 2157](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L2157)) ; commit `c85104f` ; doc [docs/api.md#recette-complète-et-tableaux-déléments](../../docs/api.md#recette-complète-et-tableaux-déléments)
- Choix : Dans un tableau fourni, ID absent crée, ID présent conserve et modifie, ancien ID omis supprime. Refuser IDs dupliqués/étrangers ; POST refuse les IDs existants. PATCH absent conserve, [] vide ; POST/PUT absent vaut vide ; null est refusé.
- Pourquoi : L’utilisateur valide explicitement le remplacement complet avec contrôle des IDs ; le front n’a pas à synchroniser plusieurs écritures.
- Revenir dessus si : Un ancien formulaire de brouillon peut encore écraser un ajout ; voir PUB-10.

### API-11 — Enfants imbriqués complets et ordre explicite des étapes
- Statut : remplacé par API-15
- Source : commit `c85104f` ; doc [docs/api.md#recette-complète-et-tableaux-déléments](../../docs/api.md#recette-complète-et-tableaux-déléments)
- Choix : Un objet de tableau est complet même en PATCH, avec validation imbriquée avant chargement. Les étapes sont ordonnées par ordre unique ; ingrédients/ustensiles par ID, sans ordre persisté de tableau. Les permutations conservent les IDs. Le document métier conserve des mentions d’ordre/unicité « proposés » ou « à valider » ; le contrat API plus récent les fixe.
- Pourquoi : raison non documentée
- Revenir dessus si : Les 1000 positions d’étapes sont occupées : un échange sans position libre donne 409 ; libérer une position.

### API-12 — Vues réelles et compteur agrégé non définis
- Statut : remplacé par API-16
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1437](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1437)) ; commit `c85104f` ; doc [docs/authentification.md#qui-peut-faire-quoi-](../../docs/authentification.md#qui-peut-faire-quoi-) ; doc [docs/audit-api-securite-2026-10-21.md#f07--aucun-parcours-api-nenregistre-une-vraie-consultation](../../docs/audit-api-securite-2026-10-21.md#f07--aucun-parcours-api-nenregistre-une-vraie-consultation)
- Choix : Souhait : un compteur public agrégé sans identité des lecteurs. Aucun compteur de visites ni enregistrement automatique sur GET n’est décidé. L’événement alimentant dateDerniereVue et le cas favori sans vue restent à définir.
- Pourquoi : L’utilisateur veut connaître les vues et garder les lecteurs privés ; une dernière vue par couple ne compte pas les visites répétées.

### API-13 — Minimum publiable non imposé au-delà du contrat courant
- Statut : à arbitrer
- Source : doc [docs/audit-api-securite-2026-10-21.md#4-règles-métier-à-décider--pas-des-vulnérabilités-automatiquement](../../docs/audit-api-securite-2026-10-21.md#4-règles-métier-à-décider--pas-des-vulnérabilités-automatiquement)
- Choix : Le contrat permet actuellement des tableaux vides et une fiche image sans fichier. Ne pas transformer les recommandations d’audit en exigences de publication acceptées.
- Pourquoi : raison non documentée
- Revenir dessus si : L’utilisateur définit un minimum d’ingrédients, étapes ou fichier image avant publication.

### API-14 — Pagination commune et filtrage avant totaux
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1437](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1437)) ; commit `c85104f` ; doc [docs/api.md#routes--slash-final-dans-la-convention-du-projet](../../docs/api.md#routes--slash-final-dans-la-convention-du-projet) ; doc [docs/audit-api-securite-2026-10-21.md#5-améliorations-secondaires-ciblées](../../docs/audit-api-securite-2026-10-21.md#5-améliorations-secondaires-ciblées)
- Choix : Utiliser Pageable (page/size/sort) et PagedModel. Appliquer les restrictions de visibilité en requête avant pagination et comptage, pour recettes, images et consultations. Les tris autorisés et un ordre stable global restent à définir.
- Pourquoi : Ne pas exposer de totaux privés ni filtrer seulement après avoir paginé.


### API-16 — Signal de vue après consultation et compteur daté
- Statut : actif
- Source : 2026-11-04 (discussion du jour) ; code non commité
- Choix : Le front signale une vue par POST après environ cinq secondes ; le back déduplique par personne/recette et compte les consultations datées. Les visiteurs anonymes ne sont pas comptés.
- Pourquoi : Le serveur seul ne sait pas si une page a été réellement consultée.
- Code : `ConsultationServiceImpl`, `RecetteController`, `Recette.nombreVues`.

### API-15 — Collections imbriquées remplacées intégralement
- Statut : actif
- Source : 2026-11-04 (discussion du jour, recette complète) ; commits `a80a39c`, `5fab064`
- Choix : Chaque collection envoyée remplace l’ancienne ; les éléments sont recréés et les IDs reçus ignorés. Les routes individuelles Étape/Ingrédient/Ustensile et RecetteTag ont été retirées ; l’écriture passe par la recette complète. Après le premier avis, toute liste envoyée donne 409 même si elle est identique ; seules les valeurs scalaires identiques et le changement d’état sont acceptés.
- Pourquoi : raison non documentée ; le flush après suppression est nécessaire avant réinsertion à cause de l’unicité de l’ordre des étapes.
- Écarté : Fusion par ID — le précédent dispositif comptait 146 lignes et compliquait les échanges d’ordre.
- Code : `RecetteServiceImpl`, `RecetteMapper`.
