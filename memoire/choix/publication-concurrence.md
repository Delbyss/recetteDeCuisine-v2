# Publication et concurrence (PUB)

Le premier avis fixe le contenu de recette ; l’état reste modifiable. Voir PUB-13 pour l’état actuel.

### PUB-01 — Anciennes dates de création et modification de recette
- Statut : remplacé par PUB-04
- Source : 2026-10-13–14 (session [01-2026-10-12.md, l. 550](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L550)) ; commit `960e3a3` ; doc [docs/modele-metier-recettes.md#recette--entité-principale](../../docs/modele-metier-recettes.md#recette--entité-principale)
- Choix : Le premier modèle conservait dateCreation et dateModification, avec mises à jour techniques.
- Pourquoi : L’utilisateur voulait initialement informer les lecteurs de la création et des changements.

### PUB-02 — Avertissement par révision et historique complet
- Statut : abandonné
- Source : 2026-10-22–23 (session [11-2026-10-22.md, l. 998](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L998)) ; non commité ; doc [docs/api.md#première-publication-contenu-figé-et-suppression](../../docs/api.md#première-publication-contenu-figé-et-suppression)
- Choix : Ne pas construire de numéro de révision métier connu du favori, d’avertissement de modification ou d’historique complet des versions.
- Pourquoi : L’utilisateur juge d’abord une date plus simple, puis choisit le gel pour éviter qu’un favori désigne une recette devenue autre chose.

### PUB-03 — Date de dernière republication abandonnée
- Statut : remplacé par PUB-04
- Source : 2026-10-22–23 (session [11-2026-10-22.md, l. 1056](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1056)) ; non commité ; doc [docs/api.md#première-publication-contenu-figé-et-suppression](../../docs/api.md#première-publication-contenu-figé-et-suppression)
- Choix : Une piste demandait d’actualiser datePublication à la republication ou à une modification publique, sans dateModification ; elle n’a pas été retenue au terme de la réflexion.
- Pourquoi : L’utilisateur cherche à informer les lecteurs, puis choisit première publication et immutabilité.

### PUB-04 — Une date de première publication, serveur et immuable
- Statut : actif
- Source : 2026-11-04 (discussion du jour) ; commit `a80a39c` ; ancienne décision du 23/10
- Choix : Ne conserver pour Recette que datePublication : nulle avant publication, fixée au premier PUBLIC y compris en POST, jamais effacée ni actualisée au retrait/restauration. Date en lecture seule, absente des entrées.
- Pourquoi : L’utilisateur ne voit pas d’intérêt à la date de création pour les autres lecteurs et valide une date unique cohérente avec le gel.
- Code : `RecetteServiceImpl.prepareSave`.

### PUB-05 — Contenu figé après première publication, photo comprise
- Statut : remplacé par PUB-13
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1133](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1133)) ; non commité ; doc [docs/api.md#première-publication-contenu-figé-et-suppression](../../docs/api.md#première-publication-contenu-figé-et-suppression)
- Choix : Un brouillon jamais publié est modifiable ; dès première publication, figer tous les champs de contenu et les liens de tags, même après retour PRIVE/ARCHIVE. Seul l’état reste modifiable ; avis/favoris restent indépendants.
- Pourquoi : Éviter qu’un favori ou un avis reste attaché à une recette transformée en une autre.
- Écarté : Conserver le droit de changer seulement imgId sur une recette publiée — piste retirée dans le choix final de gel intégral.

### PUB-06 — Nouvelle recette pour une variante, copie côté client
- Statut : actif
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1133](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1133)) ; non commité ; doc [docs/api.md#première-publication-contenu-figé-et-suppression](../../docs/api.md#première-publication-contenu-figé-et-suppression)
- Choix : Ne pas ajouter d’endpoint ou de service backend de copie. Le client peut préparer une nouvelle création et un nouvel ID ; les avis/favoris de l’original ne sont pas transférés.
- Pourquoi : L’utilisateur précise explicitement que la copie ne doit pas être gérée par le backend.

### PUB-07 — DELETE physique avant publication, archivage ensuite
- Statut : remplacé par PUB-13
- Source : 2026-10-22–23 (session [11-2026-10-22.md, l. 927](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L927)) ; non commité ; doc [docs/api.md#première-publication-contenu-figé-et-suppression](../../docs/api.md#première-publication-contenu-figé-et-suppression)
- Choix : Jamais publiée : supprimer recette et dépendances propres, dont liens tags/avis/consultations, sans supprimer comptes/tags globaux/images. Déjà publiée : archiver en conservant contenu et activités ; réponse DELETE 204. Cette décision a été remplacée le 05/11 : `ARCHIVE` a été retiré et la recette peut être supprimée ou passée en privé même si elle a des avis.
- Pourquoi : L’utilisateur choisit le critère « déjà mise en public », plus simple qu’une condition sur les vues ; le favori ne donne pas d’accès permanent après retrait. Raison historique de l’archivage, ensuite retiré.
- Écarté : Archiver seulement après une vue d’un autre compte ou maintenir l’accès aux personnes ayant un favori — options abandonnées au profit du critère publication.

### PUB-08 — Photo publiée protégée aussi sur l’API image
- Statut : remplacé par IMG-24
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1253](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1253)) ; non commité ; doc [docs/images.md#stockage-et-suppression](../../docs/images.md#stockage-et-suppression)
- Choix : Refuser en 409 le remplacement du fichier utilisé par une recette déjà publiée, même PRIVE/ARCHIVE, et partager le verrou de l’image personnelle avec la publication. La gestion générale des autres images reste inchangée.
- Pourquoi : Figer imgId ne suffit pas si l’autre route peut remplacer les octets de la même image.

### PUB-09 — Gel centralisé en service et routes enfants couvertes
- Statut : remplacé par PUB-13
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1242](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1242)) ; non commité ; doc [docs/api.md#première-publication-contenu-figé-et-suppression](../../docs/api.md#première-publication-contenu-figé-et-suppression)
- Choix : Centraliser date, comparaison avant/après et gel dans RecettePublication. Protéger les opérations des enfants et liens de tags, ancien et nouveau parent compris lors d’un déplacement. Accepter sur recette les contenus réellement identiques et PATCH vide ; changement interdit en 409 explicatif.
- Pourquoi : L’utilisateur demande services et messages adaptés ; empêcher le contournement par une route individuelle. Les callbacks de dates ne portent pas ces règles métier.
- Code : `RecettePublication` (`service`), `AbstractRecipeElementService` (`service.commons`).

### PUB-10 — Précondition client contre les anciens formulaires
- Statut : remplacé par API-19
- Source : doc [docs/dto-mappers.md](../../docs/dto-mappers.md) ; doc [docs/audit-api-securite-2026-10-21.md#f01--un-ancien-formulaire-peut-effacer-des-modifications-récentes](../../docs/audit-api-securite-2026-10-21.md#f01--un-ancien-formulaire-peut-effacer-des-modifications-récentes)
- Choix : La version JPA reste serveur et en lecture seule ; aucun ETag/If-Match ni version attendue client n’est adopté. Les brouillons restent exposés à un formulaire ancien qui remplace une collection plus récente.
- Pourquoi : raison non documentée
- Revenir dessus si : La recommandation d’un ETag/version d’agrégat/412 n’est pas une décision utilisateur.

### PUB-11 — Verrou pessimiste parent commun aux écritures
- Statut : à arbitrer
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1266](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1266)) ; non commité ; doc [docs/api.md#première-publication-contenu-figé-et-suppression](../../docs/api.md#première-publication-contenu-figé-et-suppression) ; mémoire `memoire/old/cerveau-projet-2026-10-23.md` (concurrence)
- Choix : Coordonner publication et mutations d’enfants par verrou PESSIMISTIC_WRITE commun sur la recette, avec comparaison de la version déjà chargée et 409 si périmée. Ne pas rafraîchir les cascades : la mémoire rapporte un NPE Hibernate sur les étapes.
- Pourquoi : Un test concurrent a révélé qu’une mutation enfant commencée pouvait finir après publication ; le verrou commun ferme ce contournement.
- Revenir dessus si : Valider la concurrence V2 des écritures recette sur PostgreSQL ; les tests recette mentionnés ici concernaient H2.

### PUB-13 — Contenu figé dès le premier avis
- Statut : actif
- Source : 2026-11-04 (discussion du jour, gel) ; commit `a80a39c` ; 2026-11-05 (session, dégel/suppression) ; commit `1845deb`
- Choix : Geler le contenu de recette et ses éléments tant qu’il existe un avis ; seul l’état reste modifiable. Supprimer le dernier avis déverrouille le contenu. Les recettes notées peuvent être supprimées physiquement ou passées en privé.
- Pourquoi : Empêcher la triche par modification du contenu tout en permettant le retrait d’un avis et le retrait de la recette.
- Écarté : gel à la première publication — remplacé par le premier avis.
- Code : `RecetteServiceImpl`, `AbstractService`.

### PUB-12 — Version technique distincte d’une révision métier
- Statut : actif
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1300](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1300)) ; non commité ; doc [docs/erreurs-api.md#références-reçues-et-pannes-techniques](../../docs/erreurs-api.md#références-reçues-et-pannes-techniques)
- Choix : Conserver Version JPA comme concurrence technique, distincte d’une date ou révision métier. La valeur renvoyée au client peut être comparée à PUT/PATCH ; elle n’est jamais mappée comme champ modifiable. Un conflit connu donne 409.
- Pourquoi : La version sert au contrôle technique ; le choix historique d’un gel après publication visait à éviter qu’un avis/favori suive un contenu transformé. Le gel actuel se déclenche au premier avis (PUB-13).
- Revenir dessus si : La règle des 409 est validée mais le lot F06 reste à vérifier malgré les contrats annonçant sa clôture (ERR-07).

### PUB-14 — Version du parent après remplacement de collections
- Statut : actif
- Source : 2026-11-05 (session) ; second audit non commité
- Choix : Les remplacements de collections incrémentent explicitement la version via `OPTIMISTIC_FORCE_INCREMENT`, y compris pour les collections `mappedBy`, afin qu’une version envoyée ensuite par le client puisse détecter une écriture périmée (API-19).
- Pourquoi : Le changement d’une collection inverse ne garantissait pas à lui seul l’incrément de version du parent.
- Code : `RecetteServiceImpl.remplacer`.
- Revenir dessus si : Décider le cas PUT avec contenu figé même si les listes sont identiques ; vérifier encore la concurrence recette V2 sur PostgreSQL.

