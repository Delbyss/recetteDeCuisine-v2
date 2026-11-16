# Erreurs (ERR)

Les messages métier publics sont séparés des causes techniques ; MVC et Security partagent le format.
Le gestionnaire a été réécrit le 04/11. Les anciennes vérifications de diff Old sont caduques ; la validation de la concurrence V2 reste ouverte.

### ERR-01 — ProblemDetail commun pour MVC et Security
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 1163](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1163)) ; commit `de68762` ; doc [docs/erreurs-api.md#un-format-commun-plusieurs-chemins-légitimes](../../docs/erreurs-api.md#un-format-commun-plusieurs-chemins-légitimes)
- Choix : Utiliser application/problem+json et ProblemDetail ; ApiProblemResponses partage messages/en-têtes et fabrication de réponse. Conserver les callbacks de filtres Security séparés du handler MVC.
- Pourquoi : Les filtres peuvent échouer avant MVC ; l’utilisateur demande cohérence et suppression des vrais doublons.
- Code : `ApiProblemResponses`, `GlobalExceptionHandler` (`controllers.handlers`).

### ERR-02 — Ancienne hiérarchie d’exceptions métier
- Statut : remplacé par ERR-11
- Source : 2026-10-13–16 (session [01-2026-10-12.md, l. 579](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L579)) ; commit `3676009` ; doc [docs/erreurs-api.md#validation-et-messages-publics](../../docs/erreurs-api.md#validation-et-messages-publics)
- Choix : Ancienne hiérarchie ouverte et UnauthorizedException. Le gestionnaire actuel est décrit en ERR-11.
- Pourquoi : L’utilisateur veut des messages autorisés à partager, sans détails techniques internes.
- Écarté : Tout remplacer par AuthenticationException/AccessDeniedException — les exceptions de sécurité ne couvrent pas toutes les erreurs métier.

### ERR-03 — Erreurs de saisie adaptées au type d’entrée
- Statut : actif
- Source : 2026-11-04 (discussion du jour, erreurs l. 1450-1490) ; commit `5fab064` ; contrat historique du 20/10
- Choix : Garder des traitements adaptés aux erreurs réellement présentes : validation de corps, JSON malformé, type incompatible, validation PATCH et champ multipart manquant. Les handlers sans cas d’usage (validation de paramètres et RequestParam) ont été retirés ; la réponse publique reste commune.
- Pourquoi : L’audit demandé par l’utilisateur confirme que même statut ne signifie pas doublon ; les API d’erreur sources diffèrent.

### ERR-04 — Erreurs de champ sans valeurs rejetées ni traces
- Statut : actif
- Source : commit `de68762` ; 2026-11-05 (session, second audit non commité) ; doc [docs/erreurs-api.md#validation-et-messages-publics](../../docs/erreurs-api.md#validation-et-messages-publics)
- Choix : Limiter errors à field/message, dédupliqués et triés ; utiliser $ pour une erreur globale. Ne pas sérialiser valeurs rejetées, objets Java ou causes. Une sortie invalide est une 500, pas une 400 client. La validation du nom de tag dans une recette mappe l’erreur vers `tags[i]` via `BadRequestException.surChamp`.
- Pourquoi : Éviter les fuites tout en donnant des messages de validation exploitables.

### ERR-05 — Statuts et en-têtes MVC préservés
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 1250](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1250)) ; commit `de68762` ; doc [docs/erreurs-api.md](../../docs/erreurs-api.md)
- Choix : Conserver les statuts/en-têtes Spring, dont Allow et Accept ; ne pas forcer type about:blank s’il est implicite. instance correspond au chemin sans paramètres.
- Pourquoi : Le test a montré que Spring 7 omet la valeur implicite de type ; le client ne doit pas dépendre de sa présence explicite.

### ERR-06 — Référence invalide distincte d’une panne de mapping
- Statut : actif
- Source : commit `de68762` ; doc [docs/erreurs-api.md#références-reçues-et-pannes-techniques](../../docs/erreurs-api.md#références-reçues-et-pannes-techniques)
- Choix : ID non positif en 400 ; référence absente en 404 explicite après contrôle d’existence. Les pannes de métamodèle, requête ou mapper restent techniques. Ne pas en déduire droits ni absence de suppression concurrente.
- Pourquoi : Éviter de masquer une panne SQL en erreur de saisie ou ressource absente.

### ERR-07 — Conflits connus traduits en 409, concurrence V2 à vérifier
- Statut : actif
- Source : 2026-11-04 (discussion du jour) ; commit `5fab064` ; historique d’audit F06 (ancienne implémentation, non applicable au diff actuel)
- Choix : Le gestionnaire V2 reconnaît les verrous et contraintes SQL connues comme 409, les contraintes inconnues comme 500. L’ancien travail de diff Old ne décrit plus le code actuel et n’est pas à reprendre ; la concurrence des écritures recette V2 reste à valider sur PostgreSQL.
- Pourquoi : La correction V2 reconnait les cas métier connus sans transformer les erreurs SQL inconnues en conflits.
- Code : `KnownConflict` (`service.commons`).
- Revenir dessus si : Vérifier la concurrence V2 des recettes sur PostgreSQL ; ne pas reprendre la vérification du diff Old.

### ERR-08 — POST des associations strict, sans upsert ni retry automatique
- Statut : actif
- Source : 2026-11-04 (discussion du jour, règles associations) ; commits `a80a39c`, `5fab064` ; 2026-11-05 (session et second audit non commité) ; contrat antérieur du 23/10
- Choix : La création d’un avis existant reste stricte et ne l’écrase pas. La consultation de vue est une exception explicite : POST fait un upsert par personne/recette. Le favori passe par PUT/DELETE idempotents, et non POST. Les contraintes SQL connues gardent leur 409.
- Pourquoi : Préserver l’association déjà créée plutôt que l’écraser silencieusement.
- Écarté : Upsert d’avis, écrasement d’un avis existant ou retry automatique. Le POST de vue est l’exception validée ; voir API-16.

### ERR-09 — Contraintes SQL nommées seulement, pas d’analyse du message
- Statut : actif
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1300](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1300)) ; non commité ; doc [docs/erreurs-api.md#références-reçues-et-pannes-techniques](../../docs/erreurs-api.md#références-reçues-et-pannes-techniques)
- Choix : Reconnaître explicitement les unicités mail/tag et, dans le lot conflits, les PK des associations et l’ordre d’étape. Traiter les FK image uniquement au DELETE image. Ne pas interpréter tout SQL comme un conflit métier.
- Pourquoi : Une erreur d’intégrité ne prouve pas à elle seule un conflit métier connu ; garder les pannes inconnues masquées.
- Revenir dessus si : Les noms PK PostgreSQL attendus n’ont été vérifiés que par simulation ; une migration peut les modifier. L’achèvement F06 reste à vérifier.

### ERR-10 — Messages d’authentification génériques
- Statut : actif
- Source : commit `c85104f` ; doc [docs/erreurs-api.md#sécurité-et-en-têtes](../../docs/erreurs-api.md#sécurité-et-en-têtes) ; doc [docs/audit-api-securite-2026-10-21.md#f09--les-401-nannoncent-pas-le-schéma-bearer](../../docs/audit-api-securite-2026-10-21.md#f09--les-401-nannoncent-pas-le-schéma-bearer)
- Choix : Garder des messages 401/403 génériques, identiques pour compte inconnu et mot de passe faux ; ne pas reclasser les pannes SQL/filtre en 401. Ne pas réintroduire Basic. L’ajout d’un challenge Bearer recommandé par F09 n’est pas encore décidé.
- Pourquoi : Éviter les fuites d’authentification et conserver une distinction entre accès refusé et panne.


### ERR-11 — Gestionnaire réécrit, exceptions fermées et causes reconnues
- Statut : actif
- Source : 2026-11-04 (discussion du jour, erreurs l. 1450-1490) ; commits `5fab064`, `2fcafcf` (opérations 501)
- Choix : `GlobalExceptionHandler` reconnait les erreurs connues en parcourant la chaîne de causes : Bean Validation au commit en 400, verrous et contraintes SQL connues en 409, SQL inconnue en 500. `BusinessException` est sealed pour les erreurs métier 400/403/404/409/413/501 ; `ContentTooLargeException` donne 413 et `UnauthorizedException` est retirée. 501 indique une fonctionnalité non disponible ; les messages 401/403 d’auth restent génériques.
- Pourquoi : Refonte demandée pour un handler propre, couvrant les cas connus avec des messages clairs hors sécurité.
- Code : `GlobalExceptionHandler`, `BusinessException`, `ContentTooLargeException`.
- Revenir dessus si : Valider les verrous de recette V2 sur PostgreSQL ; l’ancienne revue de diff Old ne correspond plus à l’état du code.

### ERR-12 — Fonctionnalité non disponible
- Statut : actif
- Source : 2026-11-05 (session) ; commit `2fcafcf`
- Choix : Les opérations de changement de mail ou mot de passe répondent 501, fonctionnalité non disponible.
- Pourquoi : Distinguer une fonction volontairement indisponible d’une erreur serveur.
- Code : `NotImplementedException`.
