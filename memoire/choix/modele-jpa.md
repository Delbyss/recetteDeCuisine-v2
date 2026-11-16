# Modèle JPA (MOD)

Identité des entités, associations et données métier de base.
Les contrats de champs restent dans les documents cités ; les choix provisoires et leurs limites sont conservés.

### MOD-01 — Recette centrale et enfants propres à chaque recette
- Statut : actif
- Source : 2026-10-13–14 (session [01-2026-10-12.md, l. 550](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L550)) ; commit `960e3a3` ; doc [docs/modele-metier-recettes.md#ingredient-etape-et-ustensile](../../docs/modele-metier-recettes.md#ingredient-etape-et-ustensile)
- Choix : Conserver Recette comme entité principale, avec Ingredient, Etape et Ustensile propres à chaque recette ; les textes peuvent se répéter entre recettes. Aucun catalogue global ni champ quantité/unité ajouté.
- Pourquoi : Le besoin porte sur des listes de texte propres à la recette.
- Code : `Recette`, `Ingredient`, `Etape`, `Ustensile` (`models`).

### MOD-02 — Catégorie enum et profil intégré à Personne
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1653](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1653)) ; commit `960e3a3` ; doc [docs/modele-metier-recettes.md#1-schéma-et-cardinalités](../../docs/modele-metier-recettes.md#1-schéma-et-cardinalités)
- Choix : Conserver Categorie comme enum et le profil dans Personne, sans table Profil distincte. Garder les valeurs enum en majuscules, sans représentation minuscule supplémentaire. Le document métier laisse encore le nom Java de Personne à choisir, contrairement aux contrats actuels et au nom de classe vérifié.
- Pourquoi : L’utilisateur renonce à la variante minuscule si elle exige du code ; aucun besoin supplémentaire ne justifie une entité Profil.
- Écarté : Conversion dédiée des catégories en minuscules — aucun intérêt pour l’utilisateur sans mécanisme automatique.
- Mise à jour 2026-11-03 (session Claude, V2) : 8 valeurs (APERITIF, ENTREE, PLAT, DESSERT, SOUPE, ACCOMPAGNEMENT, PETIT_DEJ_BRUNCH, BOISSON) sans libellé : simple étiquette de classement, le front gère libellés et icônes par code (libellé côté back ajouté puis retiré le même jour : doublon avec le front).
- Écarté (2026-11-03) : Categorie en entité avec image (rôle SYS_CATEGORIE) — table, données de départ, FK et règles d'image en plus pour un seul gain (ajout sans redéploiement) inutile au TP ; lier une enum à un ID Img est fragile avec `create-drop`.

### MOD-03 — Associations explicites plutôt que ManyToMany
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1407](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1407)) ; commit `ff6a631` ; doc [docs/cles-composees.md#correspondances](../../docs/cles-composees.md#correspondances)
- Choix : Modéliser RecetteTag, Avis et Consultation comme entités dans models/associations.
- Pourquoi : L’utilisateur valide cette forme comme plus modulable et demande le dossier pour les repérer.
- Écarté : ManyToMany direct — l’utilisateur préfère les entités d’association explicites.

### MOD-04 — IDs techniques Long pour les entités simples
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 682](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L682)) ; commit `960e3a3` ; doc [docs/cles-composees.md#structure](../../docs/cles-composees.md#structure)
- Choix : Conserver les IDs générés pour les entités simples et une base nommée BaseAbstractPersistable, cohérente avec BaseRepository.
- Pourquoi : L’utilisateur demande les termes Base et AbstractPersistable et préfère l’identité par clé primaire aux clés métier à définir partout.
- Écarté : AbstractClassicEntity — nom refusé pour garder la cohérence des commons.
- Code : `BaseAbstractPersistable` (`models.commons`).

### MOD-05 — Ancien ID artificiel des associations
- Statut : remplacé par MOD-06
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1423](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1423)) ; commit `960e3a3` ; doc [docs/cles-composees.md#structure](../../docs/cles-composees.md#structure)
- Choix : La première implémentation utilisait un ID simple et une unicité du couple pour les associations.
- Pourquoi : raison non documentée

### MOD-06 — Deux FK comme clé primaire avec une clé partagée
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1468](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1468)) ; commit `ff6a631` ; doc [docs/cles-composees.md](../../docs/cles-composees.md)
- Choix : Utiliser EmbeddedId et MapsId sur les trois associations, avec CompositeId2Long partagé (cle1/cle2), BaseCompositePersistable et contrats génériques en PK. Ne pas implémenter de clé triple.
- Pourquoi : L’utilisateur veut supprimer l’ID supplémentaire et retrouver sa clé générique réutilisée ; le nom de base doit permettre plus de deux composantes.
- Écarté : Classes de clé propres à chaque association et IdClass — alternatives proposées, non retenues dans l’implémentation demandée ; raison non documentée.
- Code : `BasePersistable`, `BaseCompositePersistable`, `CompositeId2Long`, `CompositeIdentifier` (`models.commons`).
- Revenir dessus si : Un typage empêchant de confondre clés Avis et RecetteTag devient nécessaire ; insertion/flush à confirmer sur PostgreSQL.

### MOD-07 — Égalité par clé et hash stable par type
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 714](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L714)) ; commit `ff6a631` ; doc [docs/cles-composees.md#identité-et-version](../../docs/cles-composees.md#identité-et-version)
- Choix : Conserver l’égalité par type réel et clé non nulle/complète, avec hash stable par type et prise en compte des proxies ; relations en List. Deux entités sans identité complète restent distinctes sauf même instance.
- Pourquoi : Éviter qu’un hash change à l’attribution de l’ID, sans inventer une clé métier ; les listes actuelles ne subissent pas les collisions des collections à hachage.
- Revenir dessus si : De gros HashSet d’entités ou des clés de HashMap rendent les collisions coûteuses.

### MOD-08 — Exception dans hashCode pour une entité sans ID
- Statut : abandonné
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 806](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L806)) ; commit `ff6a631`
- Choix : Ne pas ajouter l’exception proposée dans hashCode pour interdire les entités transitoires dans les collections à hachage. Le hash stable reste la solution implémentée.
- Pourquoi : La proposition impose une contrainte à tous les appels hashCode, y compris ceux des bibliothèques ; aucun besoin concret actuel ne la justifie.
- Écarté : Hash fondé sur l’ID généré et refus des objets sans ID — non retenus après discussion ; pas de validation utilisateur de cette variante.

### MOD-09 — isNew par version et contrôle des clés complètes
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1549](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1549)) ; commit `ff6a631` ; doc [docs/cles-composees.md#identité-et-version](../../docs/cles-composees.md#identité-et-version)
- Choix : Pour les associations, isNew dépend de version == null ; isComplete vérifie seulement la présence des deux composantes et protège identité et appels CRUD. Ne pas renseigner la version à la création ni modifier une PK persistée.
- Pourquoi : Une clé composée peut être renseignée avant l’insertion ; l’utilisateur valide isComplete comme contrôle utile. La version distingue nouvelle association et association chargée.
- Écarté : Ancien booléen transitoire avec PostPersist/PostLoad — inutile ici tant que la version est conservée.
- Revenir dessus si : La version est retirée ; revoir alors la détection de création.

### MOD-10 — Une FK enfant et des index explicites
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1133](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1133)) ; commit `ff6a631` ; doc [docs/modele-metier-recettes.md#ingredient-etape-et-ustensile](../../docs/modele-metier-recettes.md#ingredient-etape-et-ustensile)
- Choix : Garder une seule FK recette_id par enfant, avec navigation inverse mappedBy et index déclarés sur les références utiles. Nommer lisiblement les index et contraintes.
- Pourquoi : Retrouver les enfants et références d’image sans stockage redondant ; les FK ne suffisent pas à indexer les colonnes référençantes.
- Revenir dessus si : Un besoin mesuré justifie un index composite supplémentaire ; l’idée auteur/visibilité/archive n’est pas un choix adopté.

### MOD-11 — Contraintes de taille et bornes métier initiales
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1004](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1004)) ; commit `668e08c` ; doc [docs/api.md#openapi-et-vérification](../../docs/api.md#openapi-et-vérification)
- Choix : Borner les String et les entiers avec des limites cohérentes avec le mapping, dont titre de 3 à 150 caractères, durées facultatives non négatives, portions positives et étoiles de 1 à 5. Les plafonds sont ceux des contrats cités.
- Pourquoi : L’utilisateur autorise des valeurs initiales raisonnables et demande d’éviter les valeurs absurdes ; il pourra les ajuster.
- Revenir dessus si : Les limites ne conviennent plus au besoin métier ; ne pas confondre cette autorisation avec une demande de contraintes SQL CHECK manuelles.

### MOD-12 — Portions à 1 dans l’assemblage seulement
- Statut : à arbitrer
- Source : 2026-10-13 (session [01-2026-10-12.md, l. 550](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L550)) ; doc [docs/modele-metier-recettes.md#recette--entité-principale](../../docs/modele-metier-recettes.md#recette--entité-principale) ; doc [docs/audit-statique-2026-10-20.md#2-autres-écarts-fonctionnels-et-dintégration](../../docs/audit-statique-2026-10-20.md#2-autres-écarts-fonctionnels-et-dintégration)
- Choix : Intention utilisateur : portions non nulles, défaut 1 dans l’assemblage, jamais dans l’entité. Contradiction non résolue : l’audit A17 constate qu’omettre portions est refusé et que le défaut n’est pas assemblé ; le contrat API exige la valeur.
- Pourquoi : L’utilisateur réserve explicitement le défaut à l’assemblage ; raison non documentée.
- Revenir dessus si : Confirmer si le défaut reste souhaité ou si portions doit être fourni par le client.

### MOD-13 — Consultation regroupe historique et favori
- Statut : remplacé par MOD-16
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 634](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L634)) ; commit `ff6a631` ; doc [docs/modele-metier-recettes.md#consultation--historique-utilisateur-et-statut-favori](../../docs/modele-metier-recettes.md#consultation--historique-utilisateur-et-statut-favori)
- Choix : Conserver une Consultation par personne/recette, avec dernière vue et booléen favori ; ne pas créer une table Favori séparée. Le favori ne constitue pas automatiquement une nouvelle vue.
- Pourquoi : L’utilisateur corrige le modèle : la liaison représente d’abord la vue et peut aussi porter le favori ; la forme a été implémentée.
- Code : `Consultation` (`models.associations`).
- Remplacé le 2026-11-05 : le favori a sa propre entité ; Consultation ne porte que les vues.

### MOD-14 — Un avis par personne et recette
- Statut : actif
- Source : 2026-10-13–14 (session [01-2026-10-12.md, l. 550](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L550)) ; commit `ff6a631` ; 2026-11-05 (session) ; commit `1845deb` (date et édition)
- Choix : Un Avis par personne/recette porte une note de 1 à 5, un texte facultatif et `dateAvis`, mise à jour lors de l’édition. L’auteur peut modifier ou supprimer son avis ; l’auto-évaluation est interdite.
- Pourquoi : L’utilisateur avait demandé un seul commentaire/avis par personne et recette ; le couple donne une seule évaluation et son texte reste facultatif.
- Code : `Avis` (associations).

### MOD-15 — Dates techniques en Instant, produites par le serveur
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1653](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1653)) ; commit `b9eb890` ; 2026-11-05 (session) ; second audit non commité ; doc [docs/dto-mappers.md](../../docs/dto-mappers.md)
- Choix : Utiliser Instant et des réponses ISO 8601 ; ne pas créer de DTO de saisie date/heure/fuseau pour ce projet. Le second audit ajoute `Horodatage.maintenant()`, tronqué à la microseconde, pour les dates métier hors authentification (qui conserve `Clock`). Europe/Paris concerne la présentation éventuelle, pas le stockage.
- Pourquoi : L’utilisateur confirme que le projet reçoit les dates du serveur et n’en soumet pas. La précision à la microseconde permet d’éviter un écart entre la date retournée au POST et sa relecture en PostgreSQL.
- Écarté : DTO de date locale et fuseau en entrée — besoin retiré après clarification.

### MOD-16 — Favori indépendant de Consultation
- Statut : actif
- Source : 2026-11-05 (session) ; commit `2fcafcf`
- Choix : Modéliser `Favori` par personne/recette dans sa propre association. `Consultation` ne garde que les vues ; les lectures sont privées. Le favori peut viser sa propre recette.
- Pourquoi : Séparer l’action de marquer une recette de son historique de vues.
- Code : `Favori`, `Consultation`.

### MOD-17 — Commentaire distinct de l’avis
- Statut : actif
- Source : 2026-11-05 (session) ; commit `1845deb`
- Choix : Une recette porte plusieurs commentaires libres, datés (`dateCommentaire`). Pour une suppression douce, `supprime=true` et le texte est effacé ; l’enregistrement reste. Un commentaire ne peut pas être modifié.
- Pourquoi : Conserver l’emplacement conversationnel sans conserver le contenu retiré.
- Code : `Commentaire`.

### MOD-18 — Pseudo unique et retrait du champ archive
- Statut : actif
- Source : 2026-11-05 (session) ; commit `2fcafcf` (unicité) ; commit `1845deb` (retrait archives) ; retrait des espaces extérieurs : second audit non commité
- Choix : Le pseudo est contrôlé sans casse dans le service et soumis à une contrainte SQL unique ; la contrainte SQL garantit l’unicité exacte, pas une comparaison insensible à la casse. Le second audit retire les espaces extérieurs avant le contrôle. `archive` a été retiré de `Personne` et `EtatRecette` ne contient plus `ARCHIVE`.
- Pourquoi : L’unicité du pseudo évite l’usurpation ; l’utilisateur a jugé le champ `archive` inutile.

