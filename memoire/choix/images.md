# Images (IMG)

Rôles, stockage local et accès calculé selon l’élément utilisant l’image. `utilisee` indique une référence, pas la visibilité. La galerie personnelle conserve les images réutilisables ; les anciennes règles de cache et d’archivage sont remplacées ci-dessous. Swagger décrit les routes actuelles ; `docs/` est historique.

### IMG-01 — Ancienne image publique par personne 0
- Statut : remplacé par IMG-03
- Source : 2026-10-13–14 (session [01-2026-10-12.md, l. 606](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L606)) ; commit `c85104f` ; doc [docs/modele-metier-recettes.md#img](../../docs/modele-metier-recettes.md#img)
- Choix : L’utilisateur avait proposé un propriétaire Personne.id = 0 pour le catalogue public ; cette idée n’a pas été retenue dans l’implémentation.
- Pourquoi : Le modèle retenu sépare le compte authentifiable du rôle d’image système ; l’utilisateur avait invité à proposer une forme plus propre.

### IMG-02 — Ancien enum de visibilité PERSONNELLE/PUBLIQUE
- Statut : remplacé par IMG-03
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 634](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L634)) ; commit `960e3a3` ; doc [docs/images.md](../../docs/images.md)
- Choix : La première forme utilisait VisibiliteImage et séparait cet enum de l’archivage.
- Pourquoi : L’utilisateur suggérait un enum plutôt qu’un simple disponiblePourTous pour permettre des nuances.

### IMG-03 — Rôle STANDARD ou PERSONNELLE distinct de l’accès
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1737](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1737)) ; commit `c85104f` ; doc [docs/images.md#accès-automatique](../../docs/images.md#accès-automatique)
- Choix : STANDARD appartient au système sans propriétaire et reste publique ; PERSONNELLE appartient à un compte. Le rôle ne devient pas une visibilité choisie par le client.
- Pourquoi : L’utilisateur remplace explicitement public/private par standard/personnelle et distingue image stockée et image utilisée.
- Code : `RoleImage` (`models.enums`).

### IMG-04 — Ancienne Formula publicAccessible
- Statut : remplacé par IMG-25
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1737](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1737)) ; commit `c85104f` ; doc [docs/images.md#accès-automatique](../../docs/images.md#accès-automatique)
- Choix : Calculer l’accès avec Formula selon rôle et références : profil ou recette PUBLIC publient une image personnelle ; le dernier lien public retiré la rend privée. Une recette PRIVE/ARCHIVE ne publie pas sa photo ; un profil archivé compte encore.
- Pourquoi : Dériver l’accès de l’utilisation effective sans booléen client ni compteur à synchroniser.
- Revenir dessus si : Le sens d’un profil archivé change ; son exposition reste à décider (SEC-22).

### IMG-05 — Lecture et réutilisation d’image sont des droits différents
- Statut : actif
- Source : 2026-10-22 (session [11-2026-10-22.md, l. 778](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L778)) ; commit `c85104f` ; doc [docs/images.md#accès-automatique](../../docs/images.md#accès-automatique)
- Choix : Propriétaire garde l’accès privé ; autre compte voit une image publique mais ne peut modifier/supprimer/réaffecter une personnelle. Une privée d’autrui est masquée en 404, publique non possédée en écriture donne 403 ; écritures anonymes 401.
- Pourquoi : L’utilisateur demande explicitement ressource inexistante pour une image privée et interdit pour une publique appartenant à autrui.

### IMG-06 — Image STANDARD réelle par défaut à l’inscription
- Statut : remplacé par IMG-21
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1443](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1443)) ; commit `c85104f` ; doc [docs/images.md#accès-automatique](../../docs/images.md#accès-automatique)
- Choix : Rendre imgId facultatif à l’inscription ; réutiliser ou générer un vrai PNG STANDARD, sans faux propriétaire. Une sélection anonyme explicite doit être STANDARD existante. Protéger le CRUD STANDARD des utilisateurs.
- Pourquoi : Permettre une première inscription sans image déjà préparée et fournir réellement le fichier, pas une fiche fictive.
- Code : `DefaultImageProvider` (`service`).

### IMG-07 — Upload et stockage local pour le TP
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1760](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1760)) ; commit `c85104f` ; doc [docs/images.md#utilisation](../../docs/images.md#utilisation)
- Choix : Accepter l’upload et le téléchargement protégés avec stockage local ; le serveur impose propriétaire et rôle personnel. Le CRUD JSON reste distinct des octets et ne choisit ni chemin ni métadonnées techniques.
- Pourquoi : L’utilisateur confirme l’ajout de vrais fichiers et du stockage local après constat qu’ils manquaient.

### IMG-08 — JPEG et PNG réels, SVG et GIF refusés
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1737](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1737)) ; commit `c85104f` ; doc [docs/images.md#validation-du-fichier](../../docs/images.md#validation-du-fichier)
- Choix : Identifier signature/format réel, borner le décodage, recopier les pixels et réencoder. Ne pas faire confiance au nom, à l’extension ou au MIME client ; ne pas conserver les octets originaux.
- Pourquoi : L’utilisateur exige les formats classiques, refuse SVG/GIF et veut limiter les fichiers déguisés ou actifs.
- Écarté : SVG, GIF et validation par extension/MIME seulement — formats/refus et contrôle insuffisant explicitement discutés.
- Code : `ImageSanitizer` (`service.img`), `TypeImage` (`models.enums`).

### IMG-09 — Anonymisation dédiée annulée
- Statut : abandonné
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1737](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1737)) ; commit `c85104f` ; doc [docs/images.md#validation-du-fichier](../../docs/images.md#validation-du-fichier)
- Choix : Ne pas ajouter floutage, suppression de visages ni anonymisation d’image. Le réencodage peut retirer des métadonnées mais ne rend pas les pixels anonymes.
- Pourquoi : L’utilisateur annule lui-même cette piste, jugée trop longue pour un TP.

### IMG-10 — Limites réelles centralisées sur les fichiers
- Statut : actif
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1760](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1760)) ; commit `c85104f` ; doc [docs/images.md#validation-du-fichier](../../docs/images.md#validation-du-fichier)
- Choix : Borner poids reçu/réencodé, dimensions, pixels et lecture ; conserver les limites et erreurs 400/413 du contrat images. Pas d’antivirus ni de quota global ajoutés dans ce périmètre.
- Pourquoi : Réduire le coût et les risques de décompression ; ne pas se fier à une taille annoncée ou persistée.
- Revenir dessus si : L’application est exposée : F02 demande encore débit, concurrence et quotas ; ce sont des recommandations non arbitrées.

### IMG-11 — Dossier privé et clés serveur
- Statut : actif
- Source : 2026-10-22 (session [11-2026-10-22.md, l. 680](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L680)) ; commits `c85104f`, `a80a39c` (cache actualisé) ; doc [docs/images.md#stockage-et-suppression](../../docs/images.md#stockage-et-suppression)
- Choix : Stocker hors static avec IMAGE_DIRECTORY configurable, noms UUID, refus des liens symboliques et sans chemin exposé. Lire les octets après contrôle des droits ; mêmes droits pour métadonnées et fichier. L’ancien `no-store` est remplacé par le cache privé d’une heure (IMG-22) ; ne pas retenir l’ancien en-tête CSP comme état courant.
- Pourquoi : Une ancienne URL correcte ne doit pas permettre de relire une image devenue privée.
- Code : `LocalImageStorage` (`service.img`).
- Revenir dessus si : Un autre serveur expose le dossier ; une copie déjà téléchargée peut rester dans le cache client.

### IMG-12 — Ancienne requête isReferenced distincte de publicAccessible
- Statut : remplacé par IMG-25
- Source : 2026-10-22 (session [11-2026-10-22.md, l. 664](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L664)) ; commit `c85104f` ; doc [docs/images.md#stockage-et-suppression](../../docs/images.md#stockage-et-suppression)
- Choix : Vérifier l’utilisation avant suppression via ImgRepository.isReferenced : une requête avec EXISTS sur profils et recettes de tout état, sans colonne ni champ persisté. Garder publicAccessible pour la lecture.
- Pourquoi : L’utilisateur demande une fonction, pas un état stocké ; une image privée peut encore être utilisée.
- Écarté : Renommer simplement publicAccessible en isUsed/isActif et l’utiliser pour les deux rôles — confond visibilité et référence.

### IMG-13 — Suppression propriétaire seulement et FK connues en 409
- Statut : actif
- Source : 2026-10-22 (session [11-2026-10-22.md, l. 762](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L762)) ; commit `c85104f` ; doc [docs/images.md#stockage-et-suppression](../../docs/images.md#stockage-et-suppression)
- Choix : Le propriétaire supprime une personnelle seulement sans référence ; sinon 409. Les FK restent la protection contre un ajout concurrent ; traduire les deux FK connues seulement dans le contexte DELETE image.
- Pourquoi : L’utilisateur veut pouvoir supprimer son image inutilisée et conserver toute image encore utilisée, même privée/archivée.

### IMG-14 — Compensation disque et nettoyage après commit
- Statut : actif
- Source : 2026-10-22 (session [11-2026-10-22.md, l. 762](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L762)) ; commit `c85104f` ; doc [docs/images.md#stockage-et-suppression](../../docs/images.md#stockage-et-suppression)
- Choix : Retirer un nouveau fichier au rollback ; retirer l’ancien après commit lors de remplacement/suppression. Journaliser un nettoyage échoué, en acceptant qu’un crash puisse laisser un orphelin.
- Pourquoi : Éviter de supprimer un fichier encore référencé si la transaction SQL échoue ; aucune transaction distribuée disque/BDD n’est mise en place.

### IMG-15 — tailleOctets retirée de la persistance et des DTO
- Statut : actif
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1256](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1256)) ; non commité ; doc [docs/images.md#utilisation](../../docs/images.md#utilisation)
- Choix : Ne plus stocker/exposer tailleOctets ; conserver les vérifications sur les octets reçus, réencodés et lus. La demande utilisateur précise n’est pas visible : elle est rapportée par l’assistant et confirmée dans la mémoire/les contrats.
- Pourquoi : La valeur stockée n’est pas nécessaire pour limiter les fichiers ; les contrôles doivent porter sur les octets réels.

### IMG-16 — Bibliothèque générique et table ImageAccess
- Statut : remplacé par IMG-23
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1174](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1174)) ; non commité ; doc [docs/images.md#stockage-et-suppression](../../docs/images.md#stockage-et-suppression)
- Choix : La piste de refonte a été abandonnée ; le code du 04/11 comprend désormais une galerie personnelle sans table ImageAccess.
- Pourquoi : Après plusieurs pistes, l’utilisateur demande explicitement d’oublier le redécoupage et de revenir au gel des recettes.

### IMG-17 — Purge d’images, trigger et tâche planifiée différés
- Statut : différé
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1239](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1239)) ; non commité ; doc [docs/images.md#stockage-et-suppression](../../docs/images.md#stockage-et-suppression)
- Choix : Aucune purge automatique ni tâche/trigger ajouté. Une recette publiée archivée garde la référence image et en empêche la suppression ; conserver un TODO explicite. Ne pas réinterpréter Img.archive comme une bibliothèque sans nouvel accord.
- Pourquoi : L’utilisateur revient à une solution simple et accepte de conserver la référence ; la gestion du nettoyage est reportée.

### IMG-18 — Immuabilité globale des fichiers image
- Statut : remplacé par IMG-24
- Source : 2026-10-23 (session [11-2026-10-22.md, l. 1153](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L1153)) ; non commité ; doc [docs/images.md#utilisation](../../docs/images.md#utilisation)
- Choix : L’ancien CRUD proposait une gestion mutable des octets. Dans l’API V2 aucune route ne remplace un fichier ; voir IMG-24.
- Pourquoi : L’utilisateur abandonne la refonte ; le gel doit malgré tout couvrir la photo publiée.

### IMG-19 — Ancien champ archive de Img
- Statut : remplacé par IMG-26
- Source : 2026-10-13–14 (session [01-2026-10-12.md, l. 614](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L614)) ; doc [docs/modele-metier-recettes.md#3-soft-delete](../../docs/modele-metier-recettes.md#3-soft-delete) ; doc [docs/images.md#utilisation](../../docs/images.md#utilisation)
- Choix : Ancien état : dateCreation et archive étaient conservés. Le champ archive a été retiré le 04/11 ; dateCreation est conservée.
- Pourquoi : L’utilisateur demande une date et un soft delete ; raison non documentée pour leur articulation avec le DELETE physique.


### IMG-20 — Largeur et hauteur retirées de Img
- Statut : actif
- Source : 2026-11-03 (session Claude, refonte V2) ; commit `63c1d89` (socle)
- Choix : Supprimer `largeur`/`hauteur` de `Img` et de `ImgLectureDto` (absents des DTO d'écriture et de modification). Le contrôle des dimensions au décodage (`max-dimension`, IMG sur la validation du fichier) reste inchangé.
- Pourquoi : Aucune logique du back ne les relisait (seulement écrites à l'upload par `LocalImageStorage` dans Old et exposées en lecture) ; le front lit les dimensions sur l'image elle-même si besoin.
- Code : `Img` (persistance/entities), `ImgLectureDto` (api/dtos/img).
- Revenir dessus si : Le front a besoin des dimensions avant de charger l'image ; les rajouter alors en lecture seule, calculées à l'upload.

### IMG-21 — Image facultative pour Personne et Recette
- Statut : actif
- Source : 2026-11-03 (session Claude, refonte V2) ; commit `63c1d89` (socle)
- Choix : `Personne.img` et `Recette.img` deviennent nullables (`@NotNull` retiré, `optional = true`, colonne `img_id` nullable). Les DTO gardent leur `@CopieContraintes.Include(sourceField = "img", only = NotNull)`, qui ne copie plus rien.
- Pourquoi : Simplifier ; plus besoin d'une image système imposée à chaque profil ou recette.
- Suite : `DefaultImageProvider` supprimé le même jour (plus d'image STANDARD imposée à l'inscription : sans choix, `img = null`).
- Code : `Personne`, `Recette` (persistance/entities).
- Revenir dessus si : Le front exige toujours une image ; sinon il affiche une image par défaut quand `img` est null.

### IMG-22 — Cache privé des images personnelles
- Statut : actif
- Source : 2026-11-04 (discussion du jour) ; commit `a80a39c`
- Choix : le contrôleur d’image utilise un cache privé d’une heure (`maxAge(1h).cachePrivate()`). Une copie déjà téléchargée peut rester dans le cache client.
- Pourquoi : raison non documentée ; le réglage de cache remplace les anciennes notes `no-store`.
- Code : `ImgController`.

### IMG-23 — Galerie et réutilisation des images personnelles
- Statut : actif
- Source : 2026-11-04 (discussion du jour, l. 603-626) ; commit `a80a39c`
- Choix : Garder l’historique des images personnelles retirées des recettes pour les réutiliser ou les supprimer si elles ne sont plus utilisées.
- Pourquoi : l’utilisateur veut conserver ses anciennes images comme historique réutilisable.
- Code : `ImgController`, `ImgServiceImpl`, `ImgRepository`.

### IMG-24 — Pas de route de remplacement du fichier image
- Statut : actif
- Source : 2026-11-04 (discussion du jour, l. 568-595) ; commit `a80a39c`
- Choix : Aucune route PUT/PATCH ne remplace le fichier d’une image ; la mise à jour des octets n’est pas exposée par l’API.
- Pourquoi : Simplifier le remplacement en envoyant une nouvelle image puis en changeant `imgId`, sans route dédiée de remplacement.
- Code : `ImgController`, `ImgServiceImpl`.

### IMG-25 — Visibilité et utilisation de l’image sont distinctes
- Statut : actif
- Source : 2026-11-04 (discussion du jour) ; commit `a80a39c`
- Choix : `ImgRepository.VISIBLE` détermine l’accès : image STANDARD, image personnelle du demandeur, image d’une recette visible ou image de profil. `Img.utilisee` est un `@Formula` distinct qui indique si elle est référencée et sert à la suppression/DTO. Les images suivent l’accès à leur recette ; un lien de profil est visible.
- Pourquoi : L’utilisateur veut que l’accès à l’image suive l’élément visible, tout en gardant une bibliothèque personnelle réutilisable.
- Écarté : Un champ unique mêlant visibilité et référence ; l’usage n’est pas une preuve de visibilité.
- Code : `ImgRepository`, `Img.utilisee`, `RecetteRepository.VISIBLE`.

### IMG-26 — Date de création conservée, archive de Img retirée
- Statut : actif
- Source : 2026-11-04 (discussion du jour, l. 786-790) ; commit `a80a39c`
- Choix : Garder `dateCreation`, retirer `archive` de l’entité et des DTO ; aucun workflow d’archivage d’image n’est défini.
- Pourquoi : l’utilisateur estime explicitement que `archive` ne sert à rien ; `dateCreation` est gardée pour l’affichage ou le tri.
- Code : `Img`.
