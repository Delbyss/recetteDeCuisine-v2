# Audit statique du projet — 20 octobre 2026

## Périmètre et limites

Revue demandée en environ huit minutes, niveau **Standard**, pendant qu'une autre IA modifie le projet.

- Lecture du code applicatif : entités, repositories, services, sécurité, contrôleurs, DTO, mappers, validation, OpenAPI, copie ASM et utilitaires console ; lecture de la configuration, du POM et de la documentation actuelle.
- Les sources de tests existantes ont seulement été consultées pour comprendre le périmètre des simulations. **Aucun test exécuté, ajouté ou modifié.** Aucune compilation, aucun lancement de l'application ou de Docker, aucun accès à PostgreSQL.
- Les anciens rapports de septembre sont historiques : leurs verdicts ne prouvent rien sur le code actuel. Les binaires/generated sous `target/`, l'historique Git, les réglages IDE et les scripts tiers du Maven Wrapper ne font pas l'objet d'un audit exhaustif.
- Base Git observée : `6254564`, avec de nombreuses modifications déjà présentes. Les références ci-dessous désignent les fichiers de travail lus pendant la revue, pas uniquement ce commit. Les lignes peuvent bouger avec le travail concurrent.
- **Un constat statique n'est pas une reproduction à l'exécution.** Les effets dépendant de JPA, du réseau ou d'une configuration externe sont signalés comme risques. Cette lecture ne garantit pas l'absence d'autres problèmes.

Seul ce rapport est ajouté par cet audit ; aucune correction du code n'est appliquée.

### Priorités

- **P1** : à traiter avant de conserver des données importantes ou d'ouvrir l'application à d'autres utilisateurs.
- **P2** : comportement fonctionnel incomplet, contrat incohérent ou intégration à terminer.
- **P3** : maintenance, documentation ou défaut secondaire.

Plusieurs points sont des limites de TP déjà documentées, pas des régressions découvertes ici. Ils restent recensés pour donner une vue d'ensemble.

## 1. Constats prioritaires

### A01 — P1 — Configuration destructive hors d'un profil explicitement jetable

**Sources :** `back/recetteCuisine/src/main/resources/application.yaml:18–23`, `README.md:76–81`.

`ddl-auto: create-drop` et Liquibase désactivé sont dans la configuration générale. Le commentaire « développement » n'en limite pas l'activation au profil `dev`. Hibernate est donc configuré pour recréer les tables des entités au démarrage et les supprimer à la fermeture normale. Le volume Docker ne protège pas contre cela. Les redémarrages DevTools rendent ce choix particulièrement important.

**Recommandation :** isoler cette configuration dans un profil/base jetable ; définir une configuration non destructive et des migrations avant de conserver des données. Risque déjà annoncé dans le README, mais pas empêché par la configuration.

### A02 — P1 — Authentification sans autorisations métier

**Sources :** `security/ApiSecurityConfig.java:19–26`, `controllers/commons/CrudControllerSupport.java:26–49`, `dtos/mapper/JpaEntityReferences.java:28–37` — chemins Java relatifs à `back/recetteCuisine/src/main/java/cdad/projet/recettecuisine/`.

Hors profil `dev` et inscription publique, la chaîne exige seulement d'être authentifié. Les opérations ne vérifient ni propriétaire ni auteur ni personne connectée. Le résolveur vérifie l'existence d'un ID, pas le droit de l'utiliser.

Conséquences du contrat actuel :

- un appelant autorisé par les filtres peut viser les ressources d'une autre personne ; les écritures restent également soumises à CSRF hors `dev` ;
- `auteurId`, `personneId`, `proprietaireId` et les rattachements de certains enfants proviennent du client ;
- les listes de personnes exposent les adresses mail et celles de consultations exposent les favoris/historiques sans restriction par utilisateur ;
- une référence à une image personnelle n'est pas refusée parce qu'elle appartient à quelqu'un d'autre, y compris à l'inscription publique.

**Recommandation :** relier l'identité authentifiée à Personne, puis appliquer les droits dans les services et les requêtes. Séparer profil public, données de compte et données privées. Ce manque est annoncé dans la documentation : ne pas présenter ce CRUD comme multi-utilisateur sécurisé.

### A03 — P1 — Le mode local permissif n'est pas accompagné d'une limite réseau versionnée

**Sources :** `security/DevelopmentSecurityConfig.java:11–16`, `application.yaml`, `docker-compose.yml:9–10,22–23`.

PostgreSQL et Adminer sont liés à `127.0.0.1`, mais aucune restriction équivalente `server.address` n'est imposée dans la configuration Spring versionnée. Le profil `dev` autorise toutes les requêtes et désactive CSRF.

**Risque :** une application lancée en `dev` peut être accessible au-delà du poste selon le bind effectif, le pare-feu et les surcharges externes. Le socket réellement ouvert n'a pas été inspecté.

**Recommandation :** imposer le bind local dans le profil de développement ou une protection réseau explicite. HTTP Basic ne doit pas être utilisé sur un réseau non maîtrisé sans TLS.

### A04 — P2 — PATCH ne fonctionne pas réellement comme un contrat partiel sur plusieurs ressources

**Sources :** `dtos/recette/RecetteModificationDto.java:14–39`, `controllers/RecetteController.java:37–38`, `utils/copieattribut/CopieurAnnotations.java:93–101`, `docs/api.md:66–76`.

Les contraintes de présence de l'entité sont copiées sans adaptation, puis `@Valid` valide l'objet entier. Un champ omis devient `null` et échoue sur `NotNull`/`NotBlank`. Par exemple, ne fournir que les portions d'une recette ne satisfait pas les contraintes du titre et de la catégorie. Le même principe concerne notamment Personne, Tag, les textes d'enfants, Avis et Img.

En parallèle, `@GlobalSchema(NOT_REQUIRED)` présente ces propriétés comme omissibles dans OpenAPI. **Documentation de présence et validation effective divergent.** La documentation narrative reconnaît déjà cet état intermédiaire du refactor.

**Recommandation :** traiter explicitement la présence des propriétés, sans réintroduire une adaptation cachée des règles métier dans le copieur. Ne valider que les valeurs fournies et/ou l'état final assemblé, selon le contrat choisi.

### A05 — P2 — PATCH ne permet pas d'effacer une valeur facultative avec `null`

**Sources :** `dtos/mapper/EntityDtoMapper.java:6–17`, méthodes `patch` des mappers, `docs/api.md:70–76`.

Les mappers utilisent `NullValuePropertyMappingStrategy.IGNORE`. L'absence d'un champ et son envoi explicite à `null` ont le même effet : conserver la valeur. Impossible, par exemple, de supprimer seulement la description ou les conseils avec ce PATCH.

**Recommandation :** définir un suivi de présence ou un format PATCH adapté. Conserver la distinction : absent → inchangé ; présent/null → effacé seulement si la règle métier l'autorise. Limite connue, différente d'A04.

### A06 — P2 — La version retournée ne protège pas une modification fondée sur une ancienne lecture

**Sources :** `dtos/commons/DtoVersionnage.java:11–14`, `service/commons/AbstractService.java:40–47`, bases d'entités avec `@Version`.

La version est en lecture seule JSON. Chaque écriture recharge l'état actuel et n'effectue aucune comparaison avec la version vue par le client. Deux éditions successives peuvent donc s'écraser si la seconde provient d'un écran ancien. `@Version` protège les transactions qui se chevauchent, pas à lui seul une ancienne intention client envoyée après le commit précédent.

**Recommandation :** prévoir une précondition explicite, par exemple ETag/`If-Match` ou une version attendue contrôlée. Ne pas simplement rendre la propriété JPA librement modifiable.

### A07 — P2 — DELETE expose la suppression physique alors que l'archivage reste inopérant

**Sources :** `controllers/commons/CrudControllerSupport.java:47–49`, `service/commons/AbstractService.java:77–89`, champs `archive` des entités, `docs/repositories-services.md:48–57`.

Les routes DELETE appellent `repository.delete`, pas un archivage. Les DTO d'écriture ne proposent pas l'archivage et aucun workflow dédié ne le réalise. Les lectures et résolutions de références ne filtrent pas non plus les archives.

Sans cascade REMOVE ni traitement des dépendances, une suppression d'un parent encore référencé risque d'être refusée par les FK et de finir en erreur technique. Ce dernier effet reste à confirmer sur PostgreSQL ; l'absence de politique applicative est, elle, visible dans le code.

**Recommandation :** décider explicitement archivage, suppression définitive, restauration et comportement des références ; ne pas ajouter une cascade REMOVE générale pour faire disparaître l'erreur.

## 2. Autres écarts fonctionnels et d'intégration

| ID | Priorité | Constat vérifié dans les sources | Conséquence / recommandation |
|---|---|---|---|
| A08 | P2 | `InscriptionServiceImpl.java:32–45` crée un compte, mais aucun `UserDetailsService` métier ni fournisseur d'authentification Personne n'est présent. `ApiSecurityConfig` conserve HTTP Basic temporaire. | Un compte inscrit n'est pas encore un compte utilisable pour se connecter à cette API. Terminer le workflow de connexion, sans annoncer que l'inscription suffit. Limite déjà documentée. |
| A09 | P2 | `PersonneEcritureDto.java:20–22` exige une image existante ; `JpaEntityReferences.java:34–36` la contrôle ; aucune initialisation d'image système n'est fournie dans `src/main/resources` ni au démarrage applicatif. | Une base neuve ne permet pas une inscription publique immédiate. Prévoir et documenter l'initialisation préalable d'une image publique ou une image par défaut côté serveur. Un opérateur peut actuellement préparer la base : ce n'est pas une impossibilité absolue de démarrer. |
| A10 | P2 | `Consultation.enregistrerVue()` (`models/associations/Consultation.java:50–53`) n'a aucun appel dans le code applicatif. Le mapper ne modifie que `favori`, et la date n'est pas fournie en écriture. | Les endpoints présents ne peuvent pas enregistrer une vraie vue : les consultations créées par ce chemin gardent une date nulle. Ajouter un cas d'usage de consultation distinct du changement de favori. |
| A11 | P2 | Les controllers d'enfants exposent seulement la liste globale `Pageable` et la lecture par ID ; repositories sans requêtes métier ; `RecetteLectureDto` n'expose pas les collections. | Pas de route ni filtre pour récupérer les ingrédients/étapes/ustensiles/tags d'une recette, ou les favoris d'une personne. Le client devrait parcourir des listes globales pour reconstruire le détail. Prévoir des requêtes ciblées ou une vue détaillée adaptée. |
| A12 | P2 | `Recette.java:149–152` actualise la date sur son propre UPDATE. Les services d'enfants n'actualisent pas le parent. | Modifier une étape ou un ingrédient ne met pas explicitement à jour la date/version de la recette globale. Définir la notion de modification d'une recette complète et la porter par un service métier. Limite déjà signalée dans `models/LECTURE.md:94–96`. |
| A13 | P2 | `Tag` possède `uk_tags_nom`, les étapes une unicité recette/ordre, les associations une PK composée. Aucun service ne lève `ConflictException` ; le handler traduit les `DataIntegrityViolationException` en 500 (`GlobalExceptionHandler.java:134–139`). | Les conflits prévisibles n'ont pas de traitement métier dédié. Un doublon arrivant sous forme d'erreur d'intégrité sera une 500, pas une 409 explicative. Identifier les conflits attendus tout en conservant la protection SQL et les courses concurrentes ; ne pas convertir aveuglément toute erreur SQL en 409. |
| A14 | P2 | Aucun traitement spécifique des exceptions de verrouillage optimiste dans `GlobalExceptionHandler` ; présence d'un handler générique 500 (`149–152`). | Un conflit concurrent qui remonte ainsi sera une erreur interne générique. Ajouter une réponse de conflit adaptée, distincte des pannes techniques. La classe d'exception exacte dépend du chemin JPA/Spring, non exécuté ici. |
| A15 | P2 | `ApiSecurityConfig.java:19–20` exempte seulement l'inscription de CSRF. Aucun endpoint applicatif de récupération de jeton ni configuration de cookie CSRF n'est prévu. | Le parcours d'écriture HTTP Basic hors `dev` n'est pas documenté de bout en bout : une écriture sans jeton est refusée. Choisir et documenter la stratégie session/CSRF ou une véritable API sans état ; ne pas supprimer CSRF automatiquement sans revoir le modèle d'authentification. |
| A16 | P2 | `models/Personne.java:19–40` n'a pas d'unicité pseudo/mail ni de normalisation ; `models/Tag.java:24–29` conserve l'unicité exacte du nom. | Décision métier encore ouverte, pas une contrainte inventée : préciser quelles identités doivent être uniques et comment traiter casse/espaces avant de brancher la connexion. Aligner ensuite règles applicatives et base. |
| A17 | P2 | `models/Recette.java:85–91`, `RecetteEcritureDto` et `RecetteMapper` n'attribuent pas de portions par défaut. Le besoin décrit `1` dans l'assemblage (`docs/modele-metier-recettes.md:65`). | L'assemblage prévu n'est pas réalisé : omettre les portions est refusé, pas complété à 1. Confirmer le contrat avant de changer la validation ; ne pas mettre arbitrairement le défaut dans l'entité. |
| A18 | P2 | `models/Img.java` ne contient ni URL, ni chemin, ni contenu de fichier ; aucun endpoint de dépôt/lecture de fichier n'est implémenté. `front/` est vide. | Deux pans fonctionnels restent à construire : images réellement affichables et interface utilisateur. Ce sont des périmètres non implémentés et volontairement non inventés, pas des défauts de mapping actuels. |

## 3. Maintenance, configuration et documentation

| ID | Priorité | Constat et source | Recommandation |
|---|---|---|---|
| A19 | P2 | `CopieAnnotationsProcessor.java:46–58` réécrit les sources Java pour y actualiser les rapports ; le POM l'exécute en `process-classes` (`pom.xml:166–176`). | Une construction n'est pas uniquement une production de fichiers sous `target/`. Signaler cet effet aux contributeurs et coordonner build/édition. Si les rapports doivent rester dans les DTO, prévoir une protection contre les modifications concurrentes ; voir R02. |
| A20 | P3 | Les contraintes effectives des DTO dépendent de la transformation ASM après javac. `VerificationCopieAttributs` bloque les classes non préparées ; `compile` seul ne réalise pas la copie. | Couplage important à conserver visible : IDE, lancement direct, empaquetage et outils doivent utiliser le bon cycle Maven. Le garde-fou est utile et le README explique déjà la préparation ; ce n'est pas une preuve que le mécanisme est cassé. Éviter de multiplier d'autres mécanismes implicites autour. |
| A21 | P3 | `Personne.java:35–40` inclut l'adresse mail dans le `toString` Lombok, alors que `models/LECTURE.md:29–31` annonce son exclusion. | Corriger le contrat et éviter l'adresse complète dans les représentations destinées aux logs. **Aucune fuite effectivement journalisée n'a été constatée pendant cet audit.** |
| A22 | P3 | `application.yaml:10–14` et `docker-compose.yml:5–8` portent en dur la connexion et les identifiants de démonstration. | Acceptable pour une base locale jetable, mais configuration peu portable et à ne pas réutiliser telle quelle hors TP. Prévoir des surcharges d'environnement et des identifiants propres à chaque environnement. Il ne s'agit pas ici de secrets de production découverts. |
| A23 | P3 | `docker-compose.yml:20` utilise `adminer:latest` ; `postgres:17-alpine` est également un tag mutable. | Un démarrage ultérieur peut prendre une image différente. Épingler une version précise, voire un digest si une reproductibilité stricte est requise. Aucune vulnérabilité d'image n'a été recherchée ou démontrée. |
| A24 | P3 | `back/recetteCuisine/.mvn/wrapper/maven-wrapper.properties` fixe l'URL Maven, mais pas `distributionSha256Sum` ; les scripts prévoient pourtant cette vérification. | Ajouter une empreinte obtenue d'une source de confiance si l'on veut vérifier l'intégrité attendue de la distribution au-delà de HTTPS. Durcissement recommandé, pas preuve de téléchargement compromis. |
| A25 | P3 | Les groupes `CreateGroup`/`UpdateGroup`, `ValidUtils`, `ValidDateRange` et les utilitaires console n'ont pas d'appel depuis le parcours applicatif actuel. Les anciens rapports citent des classes désormais absentes. | Clarifier ce qui est socle conservé, code d'exemple ou historique. Ne rien supprimer automatiquement : certains éléments peuvent être intentionnels. Les anciens verdicts ne doivent pas servir de liste de corrections actuelle. |
| A26 | P3 | `AffichageConsole.afficherDate` utilise `println` (`62–72`) malgré son contrat sans saut de ligne ; `afficherDateAvecSautDeLigne` en ajoute ensuite un deuxième (`83–85`). | Corriger l'affichage ou sa documentation. Défaut réel mais hors parcours HTTP actuel. |
| A27 | P3 | `LectureConsole.lectureBoolean` se rappelle récursivement pour chaque saisie invalide (`291–311`). | Remplacer la récursion par une boucle pour éviter l'accumulation des appels et un risque d'épuisement de pile après de nombreuses saisies invalides. Utilitaire actuellement non appelé par l'application web. |
| A28 | P3 | Plusieurs passages documentaires contredisent les types et annotations actuels ; détails ci-dessous. | Harmoniser après stabilisation du refactor concurrent, sans réécrire ses documents pendant qu'il travaille dessus. |

### Détails documentaires d'A28

- `docs/erreurs-api.md:30` annonce encore PATCH avec `UpdateGroup`, alors que les contrôleurs utilisent `@Valid` sans ce groupe.
- `docs/api.md:123–126` annonce encore `CreateGroup` et « le même DTO » en entrée/sortie, contrairement à `PersonneInscriptionDto` et `PersonneLectureDto`. Ce passage contredit aussi le début du même document.
- `docs/repositories-services.md:58–59` parle encore de DTO communs aux entrées/sorties.
- `models/LECTURE.md:115–116` annonce dix Request/dix Response au lieu des contrats Lecture/Écriture/Modification.
- `README.md:64` dit qu'aucune entité métier n'a été restaurée alors que les entités sont présentes. L'absence de données initiales et l'absence d'entités sont deux choses différentes.
- `docs/modele-metier-recettes.md:1` commence par `a o#` et ne forme pas le titre Markdown attendu.
- Voir également A21 pour la contradiction concernant le mail dans `toString`.

## 4. Risques supplémentaires à confirmer, sans les présenter comme des bugs reproduits

### R01 — Validation de l'état final d'une image modifiée partiellement

**Sources :** `dtos/img/ImgModificationDto.java`, `dtos/mapper/ImgMapper.java`, `models/Img.java:44–48`, `GlobalExceptionHandler.java:96–107,149–152`.

Une image publique sans propriétaire peut recevoir un PATCH demandant seulement `PERSONNELLE`. Le DTO n'évalue pas la cohérence avec l'état existant ; le mapper change la visibilité et conserve le propriétaire nul. L'entité dispose bien d'un garde-fou `@AssertTrue`, mais son rejet intervient alors dans le cycle JPA.

**Incertitude :** une exception de validation levée au flush/commit peut être enveloppée et ne pas arriver au handler des `ConstraintViolationException` directes ; la réponse pourrait être une 500. Le chemin exact n'a pas été exécuté. Prévoir une validation explicite de l'état final dans le workflow métier.

### R02 — Écrasement possible d'une édition concurrente par le générateur de rapports

**Sources :** `CopieAnnotationsProcessor.java:54–58,117–127`.

Le contenu Java est lu, transformé en mémoire, puis réécrit plus tard. Avant remplacement, `ecrire` compare le fichier courant au résultat souhaité, mais ne vérifie pas qu'il correspond toujours à la version initialement lue. Une édition entre lecture et remplacement peut donc être écrasée. L'écriture atomique ne résout pas ce conflit de versions.

**Recommandation :** vérifier l'empreinte initiale avant remplacement et interrompre proprement en cas de changement, ou éviter l'écriture des sources pendant le build. Aucun écrasement n'a été observé ici et aucun build n'a été lancé.

### R03 — Traitement global non transactionnel des fichiers

**Source :** `CopieAnnotationsProcessor.java:57–59,117–128`.

Les analyses sont préparées avant les écritures et chaque fichier est remplacé atomiquement, ce qui est positif. Mais une erreur d'E/S après quelques remplacements laisse un ensemble partiellement modifié : il n'y a pas de transaction couvrant toutes les classes et tous les rapports. Le trigger ne sera pas publié, sans annuler les remplacements précédents.

**Recommandation :** documenter la récupération après échec et distinguer atomicité d'un fichier et atomicité du traitement entier. Aucun incident d'E/S n'a été provoqué.

### R04 — Nullabilité OpenAPI : contraintes répétables et groupes

**Source :** `controllers/config/openapi/DtoModelResolver.java:74–81`.

`forbidsNull` parcourt les types d'annotations et leurs méta-contraintes, mais pas les annotations contenues dans un conteneur répétable. Il ne tient pas non plus compte des groupes de validation actifs. Une contrainte de présence uniquement encapsulée dans une annotation `*.List`, ou limitée à un groupe non actif, peut donc être mal représentée.

**Portée :** cas d'extension du résolveur ; aucun champ de production utilisant actuellement cette forme n'a été identifié. Ne pas annoncer une erreur générale de Swagger sur les DTO présents.

### R05 — Réordonnancement d'étapes et paramètres de tri

**Sources :** `models/Etape.java:16`, `controllers/EtapeController.java`, `CrudControllerSupport.java:26–27`.

- L'unicité recette/ordre protège les données, mais aucun workflow atomique n'échange l'ordre de deux étapes. Deux PUT naïfs peuvent entrer en conflit sur l'ordre intermédiaire ; un changement temporaire nécessite plusieurs requêtes et n'est pas atomique.
- Les listes transmettent directement le tri `Pageable` à JPA. Aucun tri stable par défaut ni contrôle métier des propriétés triables n'est défini dans le projet. Les pages peuvent manquer de stabilité sans ordre explicite ; la réponse exacte à une propriété de tri inconnue reste à vérifier.

**Recommandation :** proposer une opération de réordonnancement si nécessaire, un tri déterministe et un contrat des champs triables.

## 5. Ordre de traitement recommandé

1. **Sécuriser le cadre d'usage** : base jetable explicitement choisie, absence d'exposition involontaire, droits avant ouverture multi-utilisateur (A01–A03).
2. **Terminer le contrat PATCH** : présence, null et validation de l'état final, en coordination avec l'autre IA (A04–A05, R01).
3. **Définir les workflows métier** : identité/connectivité du compte, images initiales, archivage, consultations, détail de recette, conflits et concurrence (A06–A18).
4. **Protéger le travail concurrent et clarifier les mécanismes de build**, puis harmoniser la documentation et les utilitaires (A19–A28, R02–R05).

Ne pas corriger mécaniquement les éléments suivants : les DTO séparés et les champs explicitement déclarés sont un choix actuel ; les limites numériques ne sont pas des erreurs démontrées ; une FK restrictive n'est pas à remplacer automatiquement par une cascade ; l'absence de stockage image ne justifie pas d'inventer son modèle. Les décisions métier ouvertes nécessitent confirmation.
