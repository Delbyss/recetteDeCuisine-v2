# Outillage et conventions (OUT)

Conventions imposées par l’utilisateur, construction et cadre volontaire du TP.
Les tests se lancent quand ils sont utiles selon OUT-26 ; les anciens audits ne sont pas des décisions à appliquer automatiquement.

### OUT-01 — Socle Java 25, Spring Boot et PostgreSQL
- Statut : actif
- Source : 2026-10-12–13 (session [01-2026-10-12.md, l. 177](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L177)) ; commit `fc54b2b` ; mémoire [du 23/10](../old/cerveau-projet-2026-10-23.md)
- Choix : Conserver Java 25, Spring Boot 4.1.1, Maven, JPA, Validation et Security, avec PostgreSQL et Adminer dans Docker pour le TP. Le socle Nuxt du front est choisi (FRONT-01).
- Pourquoi : L’utilisateur demande de reconstruire le backend et de retrouver l’interface minimale de la base ; Adminer est retrouvé dans le compose.

### OUT-02 — Ancienne base Docker sans persistance
- Statut : remplacé par OUT-03
- Source : 2026-10-12–13 (session [01-2026-10-12.md, l. 177](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L177)) ; commit `fc54b2b`
- Choix : Le premier démarrage était configuré sans conservation des données PostgreSQL à l’arrêt.
- Pourquoi : L’utilisateur présente d’abord un TP sans besoin de persistance.

### OUT-03 — Volume Docker, schéma jetable géré par Hibernate
- Statut : actif
- Source : 2026-10-13 (session [01-2026-10-12.md, l. 209](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L209)) ; commit `fc54b2b` ; doc [docs/audit-api-securite-2026-10-21.md#2-périmètre-et-limites-de-cette-revue](../../docs/audit-api-securite-2026-10-21.md#2-périmètre-et-limites-de-cette-revue) ; 2026-10-21 (session [05-2026-10-20.md, l. 1947](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1947))
- Choix : Conserver le volume Docker recette_cuisine_data et ddl-auto create-drop ; Liquibase est désactivé. L’utilisateur confirme qu’aucune donnée utile n’est dans les tables et demande de ne plus répéter l’avertissement dans ce contexte TP.
- Pourquoi : Le volume conserve PostgreSQL mais Java doit décider de remettre ses tables à zéro ; ce caractère jetable est volontaire.
- Revenir dessus si : Des données utiles sont conservées. Les avertissements d’anciennes docs imposant un accord à tout démarrage ne doivent pas être traités comme une nouvelle préférence utilisateur.

### OUT-04 — Catalogue de commons, pas application de démonstration
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 662](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L662)) ; commit `960e3a3`
- Choix : Récupérer les blocs génériques des anciens projets dans java-socle selon l’arborescence recettes ; séparer code et mémoire/docs, avec liens utiles et conventions évolutives près des dossiers.
- Pourquoi : L’utilisateur veut retrouver et réutiliser les commons, pas une application exemple Maven avec métier bibliothèque.
- Écarté : Socle application démo, tests de démo, packages cdad d’exemple, métier bibliothèque et fichiers racine Maven inutiles au catalogue — explicitement refusés.

### OUT-05 — Ancienne demande de deux constructeurs
- Statut : remplacé par OUT-06
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1321](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1321))
- Choix : Une demande intermédiaire imposait constructeur vide et constructeur avec champs métier sans collections, ID/version ni dates serveur.
- Pourquoi : L’utilisateur cherchait à retrouver la forme de ses exemples, puis corrige cette demande.

### OUT-06 — Entités avec NoArgsConstructor et setters seulement
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1394](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1394)) ; commit `ff6a631` ; doc [docs/cles-composees.md#création-et-lecture](../../docs/cles-composees.md#création-et-lecture)
- Choix : Utiliser uniquement NoArgsConstructor pour les entités puis remplir par setters ; ni constructeur métier ni RequiredArgsConstructor.
- Pourquoi : L’utilisateur dit explicitement ne pas vouloir s’embêter avec RequiredArgsConstructor.
- Écarté : Constructeur à arguments et RequiredArgsConstructor — demande intermédiaire retirée et variante Lombok refusée.

### OUT-07 — Messages explicites sur toutes les contraintes
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1287](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1287)) ; commit `668e08c` ; doc [docs/erreurs-api.md#validation-et-messages-publics](../../docs/erreurs-api.md#validation-et-messages-publics)
- Choix : Chaque annotation de validation doit déclarer un message explicite, en suivant la structure des exemples utilisateur.
- Pourquoi : L’utilisateur reproche les contraintes sans message et impose cette convention.

### OUT-08 — Constantes privées au-dessus du champ
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1321](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1321)) ; commit `668e08c` ; doc [docs/copie-contraintes.md#sources-modes-et-sélection](../../../recetteDeCuisineOld/docs/copie-attributs.md#sources-modes-et-sélection)
- Choix : Pour une borne partagée, placer une constante private static final juste au-dessus du champ ; la réutiliser dans validation, longueur SQL et message, sans classe globale de constantes métier.
- Pourquoi : Changer une seule valeur et éviter les répétitions tout en gardant la règle proche du champ.

### OUT-09 — Retrait des Check manuels et longueur enum superflue
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1287](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1287)) ; commit `ff6a631`
- Choix : Retirer les annotations Hibernate Check dépréciées demandées ; ne pas les remplacer par de nouveaux CHECK SQL manuels sans décision. Retirer length des enums dans les entités.
- Pourquoi : L’utilisateur juge le Check inutile à côté de Min/Max et veut suivre ses conventions ; cela ne prouve pas l’équivalence technique de validation Java et contrainte SQL.
- Écarté : Remplacer Check par CheckConstraint Jakarta — seulement proposé dans la session 02, jamais accepté ; l’utilisateur demande ensuite le retrait.

### OUT-10 — Getter/Setter de classe acceptés sans préférence absolue
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1300](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1300)) ; commit `ff6a631`
- Choix : Conserver Getter/Setter au niveau classe si utiles, en respectant les exemples ; ne pas présenter ce placement comme une préférence utilisateur irrévocable.
- Pourquoi : L’utilisateur accepte cette forme « à la limite », tout en demandant d’en conserver la nuance.

### OUT-11 — ToString sans relations ni listes, mail exclu
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1367](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1367)) ; commit `ff6a631` ; doc [docs/audit-statique-2026-10-20.md#3-maintenance-configuration-et-documentation](../../docs/audit-statique-2026-10-20.md#3-maintenance-configuration-et-documentation)
- Choix : Inclure les champs simples, avec le format de sélection actuel accepté, sans collections ni chargement de table ; exclure le hachage. Mail exclu : vérifié dans le code le 2026-11-02 (`Personne.adresseMail` sans `@ToString.Include`, mode `onlyExplicitlyIncluded`) ; le constat A21 de l'audit statique est donc périmé.
- Pourquoi : L’utilisateur veut les informations simples complètes sans lazy ; il accepte le format malgré sa préférence initiale différente.

### OUT-12 — Pipeline javac/MapStruct puis ASM avant tests et JAR
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1839](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1839)) ; commit `b9eb890` ; doc [docs/copie-contraintes.md#construction-et-lancement](../../../recetteDeCuisineOld/docs/copie-attributs.md#construction-et-lancement)
- Choix : Exécuter la copie en process-classes, après compilation et génération MapStruct, avant tests/packaging ; compile seul ou DevTools seul ne suffit pas. Un lancement IDE direct doit préparer les classes.
- Pourquoi : Les DTO doivent réellement porter les annotations avant validation et génération OpenAPI ; éviter un lancement avec classes incomplètes.

### OUT-13 — Maven Wrapper partagé et lancement depuis tout IDE
- Statut : actif
- Source : commit `fe896d7` ; doc [docs/copie-contraintes.md#construction-et-lancement](../../../recetteDeCuisineOld/docs/copie-attributs.md#construction-et-lancement)
- Choix : Conserver le Wrapper versionné et le lancement Maven Spring Boot qui passe par process-classes sans exécuter les tests. Ne pas imposer un mécanisme propre à un IDE.
- Pourquoi : raison non documentée

### OUT-14 — DevTools déclenché après transformation finale
- Statut : actif
- Source : commit `ce6277f` ; doc [docs/copie-contraintes.md#construction-et-lancement](../../../recetteDeCuisineOld/docs/copie-attributs.md#construction-et-lancement)
- Choix : Publier .reloadtrigger seulement si classes/ressources finales ont changé et après copie/rapports réussis. DevTools surveille ce signal ; éviter compilation interne IDE concurrente.
- Pourquoi : Empêcher les redémarrages pendant les étapes intermédiaires de javac/ASM et les boucles causées par les rapports.

### OUT-15 — Javadoc et bilans de traitement visibles
- Statut : actif
- Source : 2026-10-14–16 (session [01-2026-10-12.md, l. 2011](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L2011)) ; commit `056c051` ; doc [docs/copie-contraintes.md#construction-et-lancement](../../../recetteDeCuisineOld/docs/copie-attributs.md#construction-et-lancement)
- Choix : Documenter les rôles du mécanisme de copie et journaliser les bilans build/démarrage, même quand aucun fichier ne change ; distinguer INFO, WARN et ERROR bloquant.
- Pourquoi : L’utilisateur ne comprenait pas les classes RuleInjection et demandait un bilan visible ; les couleurs suivent Spring/terminal.

### OUT-16 — Tests uniquement sur demande ou accord ciblé
- Statut : remplacé par OUT-26
- Source : 2026-10-21 (session [05-2026-10-20.md, l. 1963](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1963)) ; commit `c85104f` ; 2026-10-22 (session [11-2026-10-22.md, l. 818](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L818))
- Choix : Ne pas lancer automatiquement les tests ; les accords du 22/23 octobre autorisent les campagnes correspondantes sans devenir une permission générale. Pour cette base documentaire, aucun test applicatif requis ni lancé.
- Pourquoi : L’utilisateur juge les tests trop longs et coûteux en tokens dans beaucoup de cas ; préférence explicite du 21 octobre.

### OUT-17 — Audit point par point et accord avant correction
- Statut : actif
- Source : 2026-10-22 (session [11-2026-10-22.md, l. 3](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L3)) ; commit `c85104f` ; doc [docs/audit-api-securite-2026-10-21.md#2-périmètre-et-limites-de-cette-revue](../../docs/audit-api-securite-2026-10-21.md#2-périmètre-et-limites-de-cette-revue)
- Choix : Lire les audits de manière critique, expliquer un problème à la fois, puis corriger après accord métier. Une recommandation d’audit n’est ni une décision ni une preuve de bug reproduit ; prévenir avant extension du périmètre.
- Pourquoi : L’utilisateur veut décider si chaque comportement est normal et éviter les modifications hors cadre.

### OUT-18 — Réponses brèves, vérifiées et profondeur adaptée
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1181](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1181)) ; 2026-10-14 (session [01-2026-10-12.md, l. 1336](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1336)) ; 2026-10-21 (session [05-2026-10-20.md, l. 1604](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1604))
- Choix : Distinguer faits, hypothèses et recommandations, signaler ce qui n’est pas vérifiable et éviter les lectures/délégations inutiles. Demander la profondeur avant un travail long non déjà cadré ; ne pas redemander mécaniquement pour une direction précise.
- Pourquoi : L’utilisateur impose exactitude et sobriété après des réponses aléatoires et une consommation excessive ; il nuance ensuite les demandes répétitives de niveau.

### OUT-19 — Architecture flexible sans refonte standard imposée
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 3](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L3)) ; commit `de68762` ; doc [docs/dto-mappers.md](../../docs/dto-mappers.md)
- Choix : Préserver une conception lisible, évolutive et flexible, avec répétitions évitées et source de vérité ; ne pas figer les choix de l’assistant comme préférences utilisateur. Ne pas remplacer automatiquement l’architecture expérimentale par un modèle connu.
- Pourquoi : L’utilisateur demande explicitement ce mode de collaboration et de centralisation.

### OUT-20 — Git à la racine, main et dépôt GitHub privé
- Statut : actif
- Source : 2026-10-12–13 (session [01-2026-10-12.md, l. 160](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L160)) ; commit `fc54b2b` ; 2026-10-20 (session [05-2026-10-20.md, l. 1341](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L1341))
- Choix : Suivre front et back ensemble à la racine, branche main, ignore des générés/IDE/secrets et dépôt GitHub privé. Sauvegarder par add/commit/push selon la demande, avec merge seulement si une branche réelle doit être intégrée.
- Pourquoi : Après la perte de ses sources, l’utilisateur demande une sauvegarde Git et GitHub privée ; il corrige ensuite « merge » en « commit ».

### OUT-21 — Préserver fichiers et changements d’autres travaux
- Statut : actif
- Source : 2026-10-20 (session [07-2026-10-20.md, l. 3](/home/h-delaplace/.local/state/cerveau-recette/sessions/07-2026-10-20.md#L3)) ; doc [docs/audit-statique-2026-10-20.md#périmètre-et-limites](../../docs/audit-statique-2026-10-20.md#périmètre-et-limites) ; mémoire `memoire/old/cerveau-projet-2026-10-23.md`
- Choix : Ne pas inclure ou écraser automatiquement les modifications étrangères ; préserver les dossiers back/espace-ia et back/espaceTemporaireIa et le rapport d’audit statique local. La mémoire les cite comme périmètre à conserver.
- Pourquoi : Conserver le travail utilisateur et celui des autres sessions ; l’utilisateur autorise une vérification parallèle sans interférence.

### OUT-22 — Distinguer vérification H2 et PostgreSQL réel
- Statut : actif
- Source : 2026-10-13 (session [01-2026-10-12.md, l. 193](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L193)) ; 2026-10-22 (session [11-2026-10-22.md, l. 858](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L858)) ; doc [docs/images.md#vérification](../../docs/images.md#vérification)
- Choix : Ne pas présenter les tests MVC/H2/mocks comme une validation PostgreSQL complète ou un pourcentage de couverture. Le raccord initial Java/PostgreSQL est rapporté réussi en session 01 ; les nouveaux workflows n’ont pas cette validation réelle.
- Pourquoi : Les environnements et scénarios testés ne sont pas équivalents ; l’utilisateur demande une revue complémentaire de couverture après le push, restée non exhaustive.
- Revenir dessus si : Une validation PostgreSQL ou une revue exhaustive de couverture est explicitement menée ; ne pas annoncer la tâche F06 achevée sur le seul chiffre de tests des docs.


### OUT-23 — Renommer le copieur en `copiecontraintes`, doc courte + Javadoc
- Statut : actif
- Source : 2026-11-03 (session Claude, revue du copieur) ; 2026-11-09 (discussion Claude Code, correctifs getters/interfaces, non commité)
- Choix : Package `utils/copieattribut` → `utils/copiecontraintes` ; classes `CopieConstraint` → `CopieContraintes`, `CopieAnnotationsProcessor` → `LanceurCopieContraintes`, `CopieurAnnotations` → `MoteurCopieContraintes`, `AnnotationsCopiees` → `MarqueurMembreCopie`, `CopieEffectuee` → `TamponCopieDto`, `VerificationCopieAttributs` → `VerificationCopieDemarrage` ; constantes `COPY/REMOVE/APPLIED/INJECTED` → `CONFIGURATION/EXCLUDE/TAMPON_DTO/MARQUEUR_MEMBRE`. Doc `docs/copie-contraintes.md` réduite (rôle/utilisation, architecture) ; le détail passe en Javadoc. Logique inchangée.
- Pourquoi : Noms franglais et proches (`CopieurAnnotations`/`AnnotationsCopiees`) peu clairs ; l'utilisateur veut comprendre en ouvrant le code. Ce qui est copié = contraintes, pas tous les attributs.
- Revenir dessus si : Les anciens noms réapparaissent dans `choix/` (entrées antérieures réécrites aux nouveaux noms ; doc complète d'origine : `../recetteDeCuisineOld/docs/copie-attributs.md`).

### OUT-24 — Copieur aligné sur Bean Validation : propriété = attribut + getters
- Statut : actif
- Source : 2026-11-03 (session Claude) ; 2026-11-09 (discussion Claude Code, correctifs getters/interfaces, non commité)
- Choix : Le copieur raisonne en propriétés (`ProprieteBean`) : contraintes de l'attribut et des getters de toute la hiérarchie source cumulées (identiques fusionnées, différentes regroupées dans le conteneur répétable, non répétable différente = erreur) ; côté DTO, copie sur l'attribut sinon sur le getter. Getter reconnu comme Hibernate Validator 9.1 (`GetterBeanValidation` : get non void, is/has boolean primitif, non static/synthétique, sans paramètre). Getters seuls pris en compte; les annotations de type dans leurs retours sont lues. Les interfaces métier et leurs types génériques sont aussi parcourus, et leur configuration entre dans l'empreinte de vérification. Include/Exclude sur attribut ou getter, contradiction = erreur. Attribut hérité d'un parent DTO partagé recevant une règle = blocage avec explication et solutions (getter à redéfinir, ou même contrainte dans le parent) ; génération automatique du getter refusée (invisible, dépend de la visibilité du parent). Contraintes posées sur un getter : console + section facultative du rapport. VERSION 8.
- Pourquoi : Les contraintes sur getter d'entité étaient perdues sans message ; même logique que Bean Validation pour éviter les bugs invisibles.
- Revenir dessus si : Hibernate Validator change sa règle de getter, ou un parent DTO partagé porte un vrai attribut métier.

### OUT-25 — Rangement cohérent des couches par domaine
- Statut : actif
- Source : 2026-11-04 (discussion du jour, clarification de auth/) ; commits `63c1d89`, `a80a39c` ; rangement initial le 03/11
- Choix : Rassembler l’authentification sous `auth/config/`, `auth/access/`, `auth/refresh/`, `auth/identite/` et `auth/dtos/`, avec `AuthService` et son implémentation à la racine de `auth/`; placer les exceptions sous `service/commons/exceptions/`; organiser les mappers comme les couches voisines (`recette/`, `associations/`, `commons/`); retirer `persistance/models/` au profit de `persistance/entities/`, `enums/`, `commons/` et `repositories/`; uniformiser le nom des dossiers d’images en `img` (les classes de traitement gardent `Image…`); placer `GlobalSchema` sous `api/config/openapi/` près de son resolver; supprimer `DatabaseConnectionCheck` redondant avec la connexion Hibernate au démarrage.
- Pourquoi : Appliquer une structure lisible et cohérente par couche/domaine, demandée explicitement ; l’utilisateur a confirmé le retrait du contrôle de connexion et le déplacement de `GlobalSchema` dans `config/openapi`.
- Écarté : Conserver `models/` comme niveau englobant ; laisser `GlobalSchema` et son resolver séparés ; conserver le contrôle SQL de démarrage qui répète une vérification déjà faite par Hibernate.

### OUT-26 — Tests ciblés quand utiles, jamais systématiques
- Statut : actif
- Source : 2026-11-04 (discussion du jour, suppression du profil guide) ; demande utilisateur sur les tests le 03/11
- Choix : Ne pas lancer les tests à chaque changement ni automatiquement ; les exécuter lorsqu’une vérification est utile. Le profil `copieur` reste ; les anciens tests guide et leur profil ont été retirés avec les tests Old incompatibles avec les contrats V2. Le scénario HTTP courant est `src/test/http/scenario.sh` (OUT-27).
- Pourquoi : L’utilisateur demande que les tests ne partent pas seuls et qu’ils ne soient pas relancés systématiquement, tout en disant de les lancer « si besoin ».
- Revenir dessus si : Les profils Maven ou l’intention de ces tests changent.

### OUT-27 — Scénario HTTP comme vérification du backend V2
- Statut : actif
- Source : 2026-11-04 (discussion du jour, ménage/test l. 1490-1500) ; commit `5fab064`
- Choix : Utiliser `back/recetteCuisine/src/test/http/scenario.sh` comme scénario portable des contrats HTTP. Le profil `copieur` et ses tests restent ; les tests guide et 24 tests repris de Old ont été retirés.
- Pourquoi : Les tests hérités reposaient sur des contrats d’API et classes supprimés ; le scénario portable couvre les routes HTTP présentes dans la V2.
- Code : `src/test/http/scenario.sh`, `ImagesDeTest.java`.

### OUT-28 — Threads virtuels activés pour le backend
- Statut : actif
- Source : 2026-11-05 (session) ; commit `41b3196`
- Choix : Garder `spring.threads.virtual.enabled=true` comme optimisation demandée. L’effet effectif sur les threads n’a pas été vérifié dans les logs ; ce réglage ne constitue pas une protection anti-abus.
- Pourquoi : L’utilisateur a demandé de conserver cette optimisation.

### OUT-29 — Proxy de développement prévu pour le front
- Statut : actif
- Source : 2026-11-05 (session) ; non commité
- Choix : Pour le front local, le proxy de développement est retenu plutôt qu’une nouvelle configuration CORS du back. Aucun proxy n’est configuré ; le proxy Vite prévu le 05/11 reste à revalider avec Nuxt.
- Pourquoi : Rester sur le flux local souhaité et préserver la vérification d’origine du refresh.
- Code : `AuthOriginFilter` compare scheme, serverName et serverPort à Origin. Attention technique non vérifiée par un test : `changeOrigin: true` change `Host` et peut provoquer 403. Aucun réglage de bind local du backend n’a été confirmé.
- Revenir dessus si : Vérifier le comportement dans la configuration Nuxt du front.
- Mise à jour : 2026-11-06 (discussion, [l. 240–671](/home/h-delaplace/.local/state/cerveau-recette/discussions/2026-11-06.md)) — Nuxt UI choisi et front présent ; aucun proxy Nuxt configuré.

### OUT-30 — Jeu d'essai conditionnel créé par les services
- Statut : actif
- Source : 2026-11-09 (session Claude Code, demande de l'utilisateur) ; non commité
- Choix : Au démarrage, créer un jeu d'essai seulement si la base ne contient aucune personne. Passer par les services pour que les règles métier soient exercées; fournir 3 profils et 11 recettes avec cas publics/privés, interactions et images CC0 accompagnées de leurs licences. L'initialisation est activée par défaut et se désactive avec `JEU_ESSAI=false`.
- Pourquoi : L'utilisateur veut des données variées et fonctionnelles qui servent aussi de seconde couche de vérification; les appels de service font échouer le démarrage si une règle métier est cassée.
- Code : `JeuEssai`, `Connexion`, `FichierJeuEssai`, `application.yaml`, `resources/jeu-essai/`.

### OUT-31 — Mettre springdoc à jour pour OpenAPI 3.1
- Statut : actif
- Source : 2026-11-09 (session Claude Code, migration demandée par l'utilisateur) ; non commité
- Choix : Passer springdoc de 3.1.0 à 3.1.1 (swagger-core 2.2.52 à 2.2.55) et conserver OpenAPI 3.1. La nouvelle version documente correctement `@Positive` avec `exclusiveMinimum: 0`.
- Pourquoi : La version précédente perdait la borne exclusive lors de la génération du schéma 3.1, faisant accepter 0 au client généré alors que le back le refuse. Le correctif upstream existe.
- Écarté : Contournement local dans le résolveur OpenAPI et retour à OpenAPI 3.0, car la mise à jour de la bibliothèque corrige le défaut sans adaptation maison.
- Code : `pom.xml`.
