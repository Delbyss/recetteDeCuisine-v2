# Erreurs (ERR)

Les messages métier publics sont séparés des causes techniques ; MVC et Security partagent le format.
Les décisions du lot conflits sont validées, mais sa clôture est contestée par la dernière session malgré les contrats mis à jour.

### ERR-01 — ProblemDetail commun pour MVC et Security
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 1163](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1163)) ; commit `de68762` ; doc [docs/erreurs-api.md#un-format-commun-plusieurs-chemins-légitimes](../../docs/erreurs-api.md#un-format-commun-plusieurs-chemins-légitimes)
- Choix : Utiliser application/problem+json et ProblemDetail ; ApiProblemResponses partage messages/en-têtes et fabrication de réponse. Conserver les callbacks de filtres Security séparés du handler MVC.
- Pourquoi : Les filtres peuvent échouer avant MVC ; l’utilisateur demande cohérence et suppression des vrais doublons.
- Code : `ApiProblemResponses`, `GlobalExceptionHandler` (`controllers.handlers`).

### ERR-02 — Exceptions métier publiques, erreurs techniques masquées
- Statut : actif
- Source : 2026-10-13–16 (session [01-2026-10-12.md, l. 579](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L579)) ; commit `3676009` ; doc [docs/erreurs-api.md#validation-et-messages-publics](../../docs/erreurs-api.md#validation-et-messages-publics)
- Choix : Conserver BusinessException et les sous-types 400/401/403/404/409 à message public explicite. Pannes de service/mapper/SQL inconnues et erreurs de sortie deviennent des 500 génériques, cause dans les logs. Ne jamais exposer cause.getMessage.
- Pourquoi : L’utilisateur veut des messages autorisés à partager, sans détails techniques internes.
- Écarté : Tout remplacer par AuthenticationException/AccessDeniedException — les exceptions de sécurité ne couvrent pas toutes les erreurs métier.

### ERR-03 — Plusieurs chemins 400 conservés
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 1218](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1218)) ; commit `de68762` ; doc [docs/erreurs-api.md#un-format-commun-plusieurs-chemins-légitimes](../../docs/erreurs-api.md#un-format-commun-plusieurs-chemins-légitimes)
- Choix : Garder des traitements distincts pour validation corps, paramètres MVC, validation explicite PATCH et JSON malformé ; mutualiser la réponse, pas la lecture de structures d’erreur différentes.
- Pourquoi : L’audit demandé par l’utilisateur confirme que même statut ne signifie pas doublon ; les API d’erreur sources diffèrent.

### ERR-04 — Erreurs de champ sans valeurs rejetées ni traces
- Statut : actif
- Source : commit `de68762` ; doc [docs/erreurs-api.md#validation-et-messages-publics](../../docs/erreurs-api.md#validation-et-messages-publics)
- Choix : Limiter errors à field/message, dédupliqués et triés ; utiliser $ pour une erreur globale. Ne pas sérialiser valeurs rejetées, objets Java ou causes. Une sortie invalide est une 500, pas une 400 client.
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

### ERR-07 — Conflits connus en 409, lot non déclaré terminé
- Statut : actif
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1297](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1297)) ; non commité ; doc [docs/erreurs-api.md#références-reçues-et-pannes-techniques](../../docs/erreurs-api.md#références-reçues-et-pannes-techniques) ; doc [docs/audit-api-securite-2026-10-21.md#f06--des-conflits-prévisibles-restent-des-erreurs-500](../../docs/audit-api-securite-2026-10-21.md#f06--des-conflits-prévisibles-restent-des-erreurs-500) ; 2026-10-23 (session [13-2026-10-23.md, l. 3](/home/h-delaplace/.local/state/cerveau-recette/sessions/13-2026-10-23.md#L3))
- Choix : Règle validée : doublons métier connus, ordre occupé et conflits de version/verrou donnent 409 ; SQL inconnu reste 500. Contradiction : docs/erreurs-api et audit F06 annoncent correction et 252 tests ; dernière session utilisateur 13 et mémoire déclarent la tâche inachevée. La règle est active, l’achèvement doit être revérifié.
- Pourquoi : L’utilisateur valide les messages adaptés aux conflits prévisibles et demande ensuite de conserver explicitement le travail inachevé.
- Code : `KnownConflict` (`service.commons`).
- Revenir dessus si : Vérifier le diff et le bilan des tests existants avant clôture ; session 11 relie son « souci nº 4 » à F06, la mémoire ancienne conserve une ambiguïté de numérotation.

### ERR-08 — POST des associations strict, sans upsert ni retry automatique
- Statut : actif
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1300](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1300)) ; non commité ; doc [docs/erreurs-api.md#références-reçues-et-pannes-techniques](../../docs/erreurs-api.md#références-reçues-et-pannes-techniques)
- Choix : Refuser un second avis, une consultation ou un lien tag avec le même couple en 409, sans modifier l’existant. Vérifier après les droits, sous verrou parent ; garder les contraintes SQL. La réalisation appartient au lot non clos ERR-07.
- Pourquoi : L’utilisateur valide une création stricte et des conflits explicites plutôt qu’un remplacement silencieux.
- Écarté : Upsert, écrasement du contenu existant ou retry automatique — non retenus dans la règle validée.

### ERR-09 — Contraintes SQL nommées seulement, pas d’analyse du message
- Statut : actif
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1300](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1300)) ; non commité ; doc [docs/erreurs-api.md#références-reçues-et-pannes-techniques](../../docs/erreurs-api.md#références-reçues-et-pannes-techniques)
- Choix : Reconnaître explicitement les unicités mail/tag et, dans le lot conflits, les PK des associations et l’ordre d’étape. Traiter les FK image uniquement au DELETE image. Ne pas interpréter tout SQL comme un conflit métier.
- Pourquoi : Une erreur d’intégrité ne prouve pas à elle seule un conflit métier connu ; garder les pannes inconnues masquées.
- Revenir dessus si : Les noms PK PostgreSQL attendus n’ont été vérifiés que par simulation ; une migration peut les modifier. L’achèvement F06 reste à vérifier.

### ERR-10 — Security générique et sans challenge Basic
- Statut : actif
- Source : commit `c85104f` ; doc [docs/erreurs-api.md#sécurité-et-en-têtes](../../docs/erreurs-api.md#sécurité-et-en-têtes) ; doc [docs/audit-api-securite-2026-10-21.md#f09--les-401-nannoncent-pas-le-schéma-bearer](../../docs/audit-api-securite-2026-10-21.md#f09--les-401-nannoncent-pas-le-schéma-bearer)
- Choix : Garder des messages 401/403 génériques, identiques pour compte inconnu et mot de passe faux ; ne pas reclasser les pannes SQL/filtre en 401. Ne pas réintroduire Basic. L’ajout d’un challenge Bearer recommandé par F09 n’est pas encore décidé.
- Pourquoi : Éviter les fuites d’authentification et conserver une distinction entre accès refusé et panne.

