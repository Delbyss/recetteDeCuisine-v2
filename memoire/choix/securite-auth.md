# Sécurité et authentification (SEC)

Authentification courante : JWT court et refresh en cookie ; autorisations liées au compte existant.
Les stratégies précédentes restent identifiées comme remplacées, sans transformer leurs explications en recommandations actuelles.

### SEC-01 — Ancien HTTP Basic et sécurité dev permissive
- Statut : remplacé par SEC-03
- Source : 2026-10-13–16 (session [01-2026-10-12.md, l. 579](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L579)) ; commit `4c1453d` ; doc [docs/authentification.md#choix-retenu](../../docs/authentification.md#choix-retenu)
- Choix : Le socle permettait une sécurité désactivée en dev et conservait le compte Spring temporaire pendant l’ajout de l’inscription.
- Pourquoi : L’utilisateur trouvait Security pénible au début ; permettre de construire le socle avant la connexion métier.

### SEC-02 — Ancienne session cookie et jeton CSRF
- Statut : remplacé par SEC-03
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1437](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1437)) ; doc [docs/authentification.md#choix-retenu](../../docs/authentification.md#choix-retenu)
- Choix : Une session HttpOnly et un jeton CSRF Spring ont été implémentés, avec route auth/csrf et transmission automatique depuis Swagger.
- Pourquoi : L’assistant a choisi cette forme pour simplifier le navigateur ; la source rapporte son implémentation, sans conserver une acceptation utilisateur détaillée.

### SEC-03 — JWT et refresh alignés sur l’exemple retrouvé
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1677](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1677)) ; commit `c85104f` ; doc [docs/authentification.md#choix-retenu](../../docs/authentification.md#choix-retenu)
- Choix : Utiliser Spring Security avec JWT 15 minutes et refresh 7 jours avec rotation, d’après last-projet/backend-java-spring-boot au snapshot 8718967. Retirer session et auth/csrf ; garder les permissions en dev également.
- Pourquoi : L’utilisateur demande explicitement le fonctionnement de cet exemple et le confirme après sa découverte.
- Écarté : JWT simple sans refresh des seuls exemples Library/Jurassic/WS — référence initiale incomplète, non retenue ; session cookie/CSRF remplacée.

### SEC-04 — Connexion par mail normalisé et BCrypt
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1387](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1387)) ; commit `c85104f` ; doc [docs/authentification.md#choix-retenu](../../docs/authentification.md#choix-retenu)
- Choix : Authentifier les comptes Personne par mail normalisé et unique, avec BCrypt commun à l’inscription et au login et fournisseurs Spring Security. Le pseudo reste un nom d’affichage. Contradiction documentaire : le modèle métier laisse encore l’unicité et la casse du mail à préciser ; le contrat d’authentification plus récent les fixe.
- Pourquoi : L’utilisateur demande stockage haché, connexion avec les comptes et reprise des exemples ; raison non documentée pour la normalisation précise.

### SEC-05 — Inscription distincte, sans mot de passe dans les sorties
- Statut : actif
- Source : commit `4c1453d` ; doc [docs/api.md#inscription](../../docs/api.md#inscription) ; doc [docs/dto-mappers.md](../../docs/dto-mappers.md)
- Choix : Séparer PersonneInscriptionDto des profils et modifications ; mot de passe en écriture seule, hachage jamais exposé. Inscription publique sans connexion automatique ; PUT/PATCH ne changent pas le mot de passe.
- Pourquoi : Le mot de passe brut sert seulement à produire le hachage ; ne pas le traiter comme une propriété ordinaire de profil.
- Code : `PersonneInscriptionDto` (`dtos.personne`), `InscriptionServiceImpl` (`service.impl`).

### SEC-06 — JWT à identité stable, compte revérifié
- Statut : actif
- Source : commit `c85104f` ; commit `1845deb` (retrait archives) ; doc [docs/authentification.md#deux-jetons-pas-deux-cookies-dauthentification](../../docs/authentification.md#deux-jetons-pas-deux-cookies-dauthentification)
- Choix : JWT HS256 à sujet ID stable, sans mail ni mot de passe, expiration absolue 15 minutes. Recharger le compte existant à chaque Bearer ; `CurrentPersonne` représente cet ID.
- Pourquoi : Conserver une identité stable même si le mail change ; recharger le compte et refuser l’authentification si le compte n’existe plus ou n’est plus utilisable.
- Code : `AuthJwtFilter` (`security.jwt`), `CurrentPersonne` (`security`).

### SEC-07 — Refresh opaque, hash en base et cookie HttpOnly
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1721](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1721)) ; commit `c85104f` ; doc [docs/authentification.md#deux-jetons-pas-deux-cookies-dauthentification](../../docs/authentification.md#deux-jetons-pas-deux-cookies-dauthentification)
- Choix : Refresh aléatoire, opaque, conservé sous forme de hash SHA-256 en base ; cookie HttpOnly SameSite Strict limité au préfixe auth. Ne pas le copier dans le JSON ni l’utiliser comme Bearer.
- Pourquoi : Suivre l’exemple demandé, sans rendre le refresh lisible à JavaScript par une seconde copie dans la réponse.
- Écarté : Refresh brut dans le corps pour clients mobiles — non ajouté dans ce chantier navigateur.

### SEC-08 — Rotation et révocation de famille commitée
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1715](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1715)) ; commit `c85104f` ; doc [docs/authentification.md#deux-jetons-pas-deux-cookies-dauthentification](../../docs/authentification.md#deux-jetons-pas-deux-cookies-dauthentification) ; mémoire [du 23/10](../old/cerveau-projet-2026-10-23.md)
- Choix : Chaque refresh consommé est remplacé ; réutilisation, expiration ou compte inactif entraînent le rejet et la révocation de famille rapportée dans la mémoire. Sérialiser création/rotation/révocation par verrou du compte et conserver la révocation malgré une réponse 401.
- Pourquoi : Éviter deux branches concurrentes et une révocation annulée par rollback ; corrections techniques validées sur H2.
- Revenir dessus si : Le futur client doit sérialiser ses refresh : deux appels concurrents peuvent être traités comme un rejeu.

### SEC-09 — Sept jours glissants sans maximum absolu ni purge
- Statut : actif
- Source : commit `c85104f` ; doc [docs/authentification.md#vérifications-et-limites](../../docs/authentification.md#vérifications-et-limites)
- Choix : Conserver la durée glissante de refresh reprise de l’exemple ; aucune durée maximale absolue distincte ni purge planifiée des familles ajoutée.
- Pourquoi : La suppression complète de compte n’est pas nécessaire dans le périmètre du TP.
- Revenir dessus si : Définir une rétention ou une reconnexion absolue sans supprimer les traces nécessaires à la détection de rejeu.

### SEC-10 — Logout révoque le refresh, pas le JWT déjà émis
- Statut : actif
- Source : commit `c85104f` ; doc [docs/authentification.md#deux-jetons-pas-deux-cookies-dauthentification](../../docs/authentification.md#deux-jetons-pas-deux-cookies-dauthentification) ; mémoire [du 23/10](../old/cerveau-projet-2026-10-23.md)
- Choix : Logout idempotent efface le cookie et révoque une famille connue ; sans refresh connu, effacement seul. Un JWT déjà émis garde son expiration résiduelle, au plus 15 minutes.
- Pourquoi : Le délai de 2 s a été retiré parce que les essais en parallèle le contournent et qu’il n’est pas utile pour ce TP ; les autres mesures dépendent de l’exposition future.

### SEC-11 — Routes à cookie protégées par JSON et origine
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1715](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1715)) ; commit `c85104f` ; doc [docs/authentification.md#protection-des-routes-à-cookie](../../docs/authentification.md#protection-des-routes-à-cookie)
- Choix : Login/refresh/logout imposent JSON et contrôlent Origin/Fetch Metadata ; même origine navigateur seulement, sans CORS ouvert. Clients sans Origin acceptés. Les routes métier utilisent uniquement le Bearer, sans session HTTP.
- Pourquoi : Retirer le jeton CSRF de session sans laisser les routes cookie accessibles à des appels forcés d’un autre site.
- Code : `AuthOriginFilter` (`security`).
- Revenir dessus si : Un front d’une autre origine ou une politique CORS est ajouté ; adapter explicitement la protection.

### SEC-12 — Secret JWT obligatoire via environnement ou env local
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1826](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1826)) ; commit `c85104f` ; doc [docs/authentification.md#vérifications-et-limites](../../docs/authentification.md#vérifications-et-limites)
- Choix : Exiger une clé Base64 d’au moins 32 octets, stable et hors Git, importable depuis .env local par application.yaml. Ne pas supposer un chargement dotenv automatique ; Secure reste configurable pour HTTPS.
- Pourquoi : Le démarrage doit échouer sans clé valide ; le .env simplifie le lancement IDE. L’utilisateur avait aussi autorisé une clé en dur pour le TP : l’implémentation a retenu le fichier local.
- Écarté : Clé JWT dans application.yaml versionné — déplacée dans .env ; motif de confidentialité donné par l’assistant, pas une interdiction utilisateur absolue.

### SEC-13 — Basic étranger ignoré, Bearer invalide refusé
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1835](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1835)) ; commit `c85104f` ; doc [docs/audit-api-securite-2026-10-21.md#7-matrice-pratique--ce-qui-est-possible-ou-non](../../docs/audit-api-securite-2026-10-21.md#7-matrice-pratique--ce-qui-est-possible-ou-non)
- Choix : Analyser seulement le schéma Bearer. Ignorer un ancien Basic sur route publique sans authentifier ; une route privée reste protégée. Un Bearer invalide reste refusé, sauf routes d’auth prévues pour permettre le renouvellement.
- Pourquoi : Firefox renvoyait d’anciens identifiants Basic et bloquait la documentation pourtant publique.

### SEC-14 — Documentation publique GET, HEAD et YAML
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1835](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1835)) ; commit `c85104f` ; doc [docs/api.md#consulter-la-documentation](../../docs/api.md#consulter-la-documentation)
- Choix : Autoriser les accès publics à Swagger et aux documents OpenAPI JSON/YAML, avec HEAD sur la documentation. Ne pas en déduire la même politique HEAD pour toutes les routes métier.
- Pourquoi : Corriger l’accès documentaire bloqué et couvrir les formats/verbres oubliés.

### SEC-15 — Profils publics sans mail, contenus filtrés
- Statut : actif
- Source : 2026-11-04 (discussion du jour, module droits/profils) ; commit `a80a39c`
- Choix : Exposer les profils sans mail ; réserver le compte privé à `/auth/me/`. Les consultations suivent la visibilité de leur recette ; elles ne sont pas rendues publiques par identité de lecteur.
- Pourquoi : raison non documentée pour le contrat actuel du profil public.
- Écarté : Exposer le mail dans les profils — le contrat le réserve au compte authentifié.

### SEC-16 — Ancienne confidentialité de l’activité par lecteur
- Statut : remplacé par SEC-27
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1466](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1466)) ; commit `c85104f` ; doc [docs/authentification.md#qui-peut-faire-quoi-](../../docs/authentification.md#qui-peut-faire-quoi-)
- Choix : Ancienne règle : consultations privées selon le lecteur et contrôle 403 avant recherche ; remplacée le 04/11 par la visibilité liée à la recette.
- Pourquoi : Ne pas révéler un lecteur ou un favori par la différence entre 403 et 404 dans l’ancien contrat.

### SEC-17 — Auteur de recette imposé par le JWT
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1996](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1996)) ; commit `c85104f` ; doc [docs/api.md#état-et-visibilité-des-recettes](../../docs/api.md#état-et-visibilité-des-recettes)
- Choix : Supprimer auteurId des entrées Ecriture et Modification ; l’attribuer dans le service à la création et le préserver en PUT/PATCH. Le conserver en lecture.
- Pourquoi : L’utilisateur constate qu’il ne doit pas avoir à choisir l’auteur ni pouvoir créer pour un autre compte.

### SEC-18 — Ancienne visibilité booléenne des recettes
- Statut : remplacé par SEC-19
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1115](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1115)) ; doc [docs/api.md#état-et-visibilité-des-recettes](../../docs/api.md#état-et-visibilité-des-recettes)
- Choix : Une étape du modèle utilisait publique et archive comme booléens. La proposition de défaut privé n’est pas à reporter sur l’état actuel.
- Pourquoi : L’utilisateur avait demandé public/privé avant de choisir un enum unique.

### SEC-19 — EtatRecette obligatoire, sans défaut backend
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 2032](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L2032)) ; commits `c85104f`, `1845deb` ; doc [docs/api.md#état-et-visibilité-des-recettes](../../docs/api.md#état-et-visibilité-des-recettes)
- Choix : Remplacer les booléens recette par un état obligatoire `PUBLIC`/`PRIVE`, sans défaut backend. L’auteur voit ses recettes dans ces états ; les autres seulement les publiques. Le champ est obligatoire en POST/PUT, omissible mais non nul en PATCH.
- Pourquoi : L’utilisateur veut que le front choisisse le défaut et que le backend impose seulement l’obligation.
- Écarté : PRIVE choisi par défaut côté backend — explicitement refusé au profit du choix du front.

### SEC-20 — Recette masquée comme introuvable
- Statut : actif
- Source : 2026-11-04 (discussion du jour, droits) ; commits `a80a39c`, `1845deb`
- Choix : Filtrer recettes, enfants, liens de tags et avis par visibilité ; accès direct via `findVisible` renvoie une 404 ordinaire si la recette est privée pour ce demandeur. `ARCHIVE` a été retiré.
- Pourquoi : raison non documentée.

### SEC-21 — Swagger manuel pour le JWT, cookie refresh automatique
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1981](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1981)) ; commit `c85104f` ; doc [docs/authentification.md#parcours-depuis-swagger](../../docs/authentification.md#parcours-depuis-swagger)
- Choix : Se connecter puis renseigner Authorize avec le JWT ; après refresh, remplacer manuellement ce JWT. Le navigateur gère le cookie HttpOnly. Aucun front, localStorage ni renouvellement automatique Swagger ajouté.
- Pourquoi : L’utilisateur veut pouvoir essayer depuis Swagger et confirme que la connexion fonctionne.

### SEC-22 — Politique de suppression complète du compte hors périmètre
- Statut : différé
- Source : 2026-11-04 (discussion du jour) ; commits `5fab064`, `1845deb` ; ancien constat F05 dans [l’audit sécurité](../../docs/audit-api-securite-2026-10-21.md#f05--les-suppressions-nont-pas-de-politique-complète)
- Choix : La route DELETE de Personne est retirée (405) pour ce TP ; aucun workflow complet de suppression n’est implémenté. Le booléen `Personne.archive` a aussi été retiré.
- Pourquoi : La suppression complète de compte n’est pas nécessaire dans le périmètre du TP.

### SEC-23 — Retrait d’activité après masquage partiellement permis
- Statut : à arbitrer
- Source : doc [docs/audit-api-securite-2026-10-21.md#f08--le-retrait-dun-favori-peut-être-bloqué-par-la-visibilité](../../docs/audit-api-securite-2026-10-21.md#f08--le-retrait-dun-favori-peut-être-bloqué-par-la-visibilité) ; 2026-11-05 (session) ; commit `2fcafcf`
- Choix : Retirer son favori après masquage est permis par `FavoriServiceImpl.retirer`. Le comportement des avis/commentaires et l’accès à la recette après masquage restent à arbitrer.
- Pourquoi : raison non documentée
- Code : `FavoriServiceImpl.retirer`.

### SEC-24 — Anti-abus et opérations sensibles non arbitrés
- Statut : à arbitrer
- Source : doc [docs/audit-api-securite-2026-10-21.md#f02--les-limites-anti-abus-sont-incomplètes](../../docs/audit-api-securite-2026-10-21.md#f02--les-limites-anti-abus-sont-incomplètes) ; doc [docs/authentification.md#vérifications-et-limites](../../docs/authentification.md#vérifications-et-limites) ; 2026-11-05 (session) ; commit `2fcafcf`
- Choix : Pas de rate limiting pour ce TP : le délai de 2 s après échec login a été essayé puis retiré, car les essais parallèles le contournent et il n’est pas utile ici. Les changements de mail et mot de passe répondent 501 ; les listes et pages ont des plafonds (API-21). Les autres mesures anti-abus restent à arbitrer selon l’exposition future.
- Pourquoi : Le délai de 2 s a été retiré car les essais en parallèle le contournent et qu’il n’est pas utile pour ce TP ; les autres mesures dépendent de l’exposition future.


### SEC-25 — Sérialiser les opérations de refresh par personne
- Statut : actif
- Source : 2026-11-04 (discussion du jour) ; commit `a80a39c` ; scénario PostgreSQL décrit dans la discussion du jour : 200/401, puis nouveau jeton refusé
- Choix : conserver le verrou SQL sur la ligne Personne et charger le refresh token après acquisition du verrou ; `AuthService` n’englobe pas ces opérations dans une transaction supplémentaire.
- Pourquoi : avec deux refresh simultanés du même jeton, le second doit voir sa révocation. Le test concurrent sur PostgreSQL a confirmé le comportement.
- Écarté : UPDATE atomique `consume` sans verrou — une révocation concurrente pourrait laisser survivre un nouveau jeton.
- Code : `RefreshTokenServiceImpl`, `PersonneRepository`.

### SEC-26 — Suppression de compte absente du TP
- Statut : actif
- Source : 2026-11-04 (discussion du jour) ; commit `5fab064`
- Choix : retirer la route DELETE des personnes (405). La suppression complète des comptes est hors périmètre du TP.
- Pourquoi : pas de suppression de compte nécessaire pour ce TP, selon l’utilisateur.

### SEC-27 — Accès aux activités selon recette et auteur
- Statut : actif
- Source : 2026-11-04 (discussion du jour) ; commits `a80a39c`, `1845deb`, `2fcafcf`
- Choix : Les consultations ne sont visibles que par leur lecteur ; les avis sont visibles selon l’accès à la recette et modifiables/supprimables par leur auteur. Une personne ne peut pas déposer d’avis sur sa propre recette. Les commentaires sont supprimables par leur auteur, jamais modifiables ; l’auteur de recette peut commenter. Les favoris sont séparés (API-20).
- Pourquoi : raison non documentée.
- Code : `AvisServiceImpl`, `CommentaireServiceImpl`, `ConsultationServiceImpl`, repositories d’associations.
