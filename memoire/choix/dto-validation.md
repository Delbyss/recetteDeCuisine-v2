# DTO et validation (DTO)

Les entités portent les règles de valeur ; les DTO déclarent leurs champs et les écarts explicites.
Copie ASM, mapping, présence PATCH et documentation OpenAPI ont des responsabilités distinctes.

### DTO-01 — Entités comme source des règles de base
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 25](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L25)) ; commit `de68762` ; doc [docs/copie-contraintes.md](../../docs/copie-contraintes.md)
- Choix : Copier automatiquement les contraintes des entités vers les DTO compilés, puis les exposer dans OpenAPI, sans recopier manuellement les règles. MapStruct convertit les données séparément.
- Pourquoi : L’utilisateur veut lisibilité, évolutivité, flexibilité et une source de vérité sans répétitions de règles.

### DTO-02 — Champs DTO explicites pour l’IDE
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 49](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L49)) ; commit `de68762` ; doc [docs/copie-contraintes.md](../../docs/copie-contraintes.md)
- Choix : Déclarer tous les attributs DTO en Java ; ne générer ni attributs, ni classe Definition, ni parent métier généré. La transformation porte sur les annotations du bytecode.
- Pourquoi : L’utilisateur rapporte avoir renoncé à copier les attributs pour garder un travail praticable dans l’IDE ; chaque contrat doit pouvoir différer.

### DTO-03 — Ancien contrat DTO unique
- Statut : remplacé par DTO-04
- Source : commit `056c051` ; doc [docs/dto-mappers.md](../../docs/dto-mappers.md)
- Choix : Une étape a unifié les DTO avant la séparation par ressource et contrat. Le détail de sa motivation n’apparaît pas dans les transcriptions fournies.
- Pourquoi : raison non documentée

### DTO-04 — Lecture, écriture et modification distinctes par ressource
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 119](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L119)) ; commit `6254564` ; doc [docs/dto-mappers.md#dto-par-ressource-et-contrat-dopération](../../docs/dto-mappers.md#dto-par-ressource-et-contrat-dopération)
- Choix : Ranger les DTO par ressource et distinguer Lecture, Ecriture et Modification ; POST/PUT partagent Ecriture. La lecture n’est jamais une entrée des mappers.
- Pourquoi : Chaque contrat doit exposer uniquement ses champs et pouvoir évoluer ; la séparation est implémentée dans le commit cité.

### DTO-05 — Parents métier CommunDto retirés
- Statut : remplacé par DTO-06
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 49](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L49)) ; commit `6254564` ; doc [docs/dto-mappers.md](../../docs/dto-mappers.md)
- Choix : Les anciens CommunDto mutualisaient les champs métier, avec des getters redéfinis pour les contraintes.
- Pourquoi : Limiter les répétitions ; cette structure imposait des champs hérités qu’un enfant ne peut retirer.

### DTO-06 — Contrats indépendants, bases techniques seulement
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 119](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L119)) ; commit `de68762` ; doc [docs/dto-mappers.md](../../docs/dto-mappers.md)
- Choix : Déclarer directement les champs métier de chaque DTO, sans CommunDto ni getters redéfinis pour porter une obligation. Conserver DtoBase pour ID/version et DtoVersionnage pour la version des associations.
- Pourquoi : L’utilisateur valide la forme obtenue ; répéter la déclaration des champs est accepté pour la clarté et les différences entre contrats.
- Code : `DtoBase`, `DtoVersionnage` (`dtos.commons`).

### DTO-07 — Ancien RuleInjection intégré dans utils
- Statut : remplacé par DTO-08
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1811](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1811)) ; commit `b9eb890`
- Choix : Le prototype séparé a été intégré au backend dans utils/ruleinjection sous le nom RuleInjection, avec DTO et mappers.
- Pourquoi : L’utilisateur demande l’intégration dans utils et valide le nom ; une seule source du mécanisme est conservée.

### DTO-08 — CopieAnnotationAttribue configurable, étape intermédiaire
- Statut : remplacé par DTO-10
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 857](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L857)) ; commit `14a9796` ; doc [docs/copie-contraintes.md](../../docs/copie-contraintes.md)
- Choix : Le remplacement de RuleInjection permettait sélection des annotations et méta-annotations, adaptations facultatives et rapport dans le DTO.
- Pourquoi : raison non documentée

### DTO-09 — Ancienne adaptation facultative des contraintes
- Statut : remplacé par DTO-10
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 707](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L707)) ; commit `14a9796` ; doc [docs/copie-contraintes.md](../../docs/copie-contraintes.md)
- Choix : attributsFacultatifs retirait NotNull et remplaçait NotBlank par OptionalNotBlank ; partialUpdateGroup adaptait aussi les règles pour PATCH.
- Pourquoi : Permettre une modification partielle avec un DTO Java dont les absences devenaient null.
- Écarté : Affaiblir les contraintes pour simuler un champ omissible — l’utilisateur refuse la confusion entre présence et valeur null.

### DTO-10 — CopieContraintes copie fidèlement les contraintes
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 917](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L917)) ; commit `de68762` ; doc [docs/copie-contraintes.md#sources-modes-et-sélection](../../../recetteDeCuisineOld/docs/copie-attributs.md#sources-modes-et-sélection)
- Choix : Restreindre le copieur aux contraintes Bean Validation, personnalisées et répétables comprises, avec paramètres, groupes et messages conservés. Ne copier ni JPA ni Jackson. `@Valid` est ajouté par le copieur quand il relie un type source à son DTO (DTO-27). Aucun mode facultatif/PATCH.
- Pourquoi : Le copieur doit copier les règles et rester dans son rôle, sans décider comment traiter un PATCH.
- Code : `CopieContraintes`, `MoteurCopieContraintes` (`utils.copiecontraintes`).

### DTO-11 — CopieContraintes initialement limitée à value et Exclude
- Statut : remplacé par DTO-12
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 917](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L917)) ; commit `de68762` ; doc [docs/copie-contraintes.md#sources-modes-et-sélection](../../../recetteDeCuisineOld/docs/copie-attributs.md#sources-modes-et-sélection)
- Choix : La simplification du 20 octobre conservait seulement les classes sources et Exclude, alors encore paramétrable pour exclure certaines contraintes.
- Pourquoi : Nettoyer les modes inutilisés et les adaptations PATCH.

### DTO-12 — Sélection globale et locale inspirée de ToString
- Statut : actif
- Source : 2026-10-22 (session [11-2026-10-22.md, l. 234](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L234)) ; commit `c85104f` ; doc [docs/copie-contraintes.md#sources-modes-et-sélection](../../../recetteDeCuisineOld/docs/copie-attributs.md#sources-modes-et-sélection)
- Choix : Retenir onlyExplicitlyIncluded sur la classe, Include avec sourceField, only ou except, et Exclude sans paramètre pour l’exclusion totale. Refuser les combinaisons contradictoires.
- Pourquoi : L’utilisateur veut un défaut global et des exceptions lisibles ; except évite l’ambiguïté de Include(exclude). sourceField est explicitement choisi.
- Écarté : Reference qui choisit aussi les contraintes, paramètre sauf ambigu et Include(exclude) — responsabilités ou lecture ambiguës ; sourceName non retenu.
- Code : `CopieContraintes` (`utils.copiecontraintes`).

### DTO-13 — Priorité des annotations locales et exclusions explicites
- Statut : actif
- Source : 2026-10-22 (session [11-2026-10-22.md, l. 66](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L66)) ; commit `c85104f` ; doc [docs/copie-contraintes.md#sources-modes-et-sélection](../../../recetteDeCuisineOld/docs/copie-attributs.md#sources-modes-et-sélection)
- Choix : Une contrainte locale remplace sa famille copiée ; les autres contraintes sources restent copiées. Exclude ne retire jamais une annotation locale.
- Pourquoi : Permettre les différences DTO sans modifier les règles de tous les contrats ni accumuler des doublons.

### DTO-14 — Nullabilité des IDs de relation copiée explicitement
- Statut : actif
- Source : 2026-10-22 (session [11-2026-10-22.md, l. 535](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L535)) ; commit `c85104f` ; doc [docs/copie-contraintes.md#utilisation](../../../recetteDeCuisineOld/docs/copie-attributs.md#utilisation)
- Choix : Relier les IDs DTO au champ relation source avec Include(sourceField, only NotNull), en gardant Positive local. Entre types différents, n’autoriser que NotNull/Null ; conserver l’exception d’image facultative à l’inscription.
- Pourquoi : L’utilisateur veut une seule source de vérité pour l’obligation d’une relation ; copier aveuglément une contrainte d’objet sur Long peut être incompatible.
- Écarté : Ajouter NotNull manuellement à toutes les relations — remplacé par la copie reliée à l’entité ; Reference limité implicitement à NotNull — rôle rejeté.

### DTO-15 — Include exige une source, Exclude sans source reste permis
- Statut : actif
- Source : 2026-10-22 (session [11-2026-10-22.md, l. 557](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L557)) ; commit `c85104f` ; doc [docs/copie-contraintes.md#rapport-dans-le-fichier-du-dto](../../../recetteDeCuisineOld/docs/copie-attributs.md#rapport-dans-le-fichier-du-dto)
- Choix : Une inclusion sans source correspondante est une erreur de build. Un champ sans correspondance, même exclu, figure dans le rapport sans bloquer ; une correspondance exclue volontairement n’y figure pas.
- Pourquoi : L’utilisateur veut détecter fautes de noms et oublis sans considérer une exclusion comme une erreur.

### DTO-16 — Rapport de correspondance conservé dans les sources DTO
- Statut : actif
- Source : 2026-10-22 (session [11-2026-10-22.md, l. 557](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L557)) ; commit `c85104f` ; doc [docs/copie-contraintes.md#rapport-dans-le-fichier-du-dto](../../../recetteDeCuisineOld/docs/copie-attributs.md#rapport-dans-le-fichier-du-dto)
- Choix : Conserver en bas du DTO les attributs source non pris en compte et les nouveaux attributs DTO sans correspondance, y compris les liens sourceField. Ne pas confondre contraintes filtrées et attributs manquants.
- Pourquoi : Le rapport doit révéler les oublis de champs ; l’utilisateur le juge utile même après simplification du copieur.
- Revenir dessus si : L’audit statique R02 signale un risque d’écrasement d’édition concurrente ; l’atomicité d’un fichier ne protège pas contre ce conflit.

### DTO-17 — Rapports stables et conservation du texte inhabituel
- Statut : actif
- Source : commit `ce6277f` ; doc [docs/copie-contraintes.md#rapport-dans-le-fichier-du-dto](../../../recetteDeCuisineOld/docs/copie-attributs.md#rapport-dans-le-fichier-du-dto) ; commit `14a9796` (protection du texte)
- Choix : Conserver la date si le rapport ne change pas ; remplacer seulement un bloc reconnu. Préserver le texte personnel ou invalide et signaler les marqueurs corrompus, sans inventer une réparation Java.
- Pourquoi : Éviter recompilations/redémarrages sans changement et suppressions de texte non reconnu ; choix technique implémenté décrit par le contrat.
- Code : `RapportCopie` (`utils.copiecontraintes`).

### DTO-18 — Garde-fou de copie au démarrage
- Statut : actif
- Source : 2026-10-13–14 (session [01-2026-10-12.md, l. 528](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L528)) ; commit `b9eb890` ; doc [docs/copie-contraintes.md#construction-et-lancement](../../../recetteDeCuisineOld/docs/copie-attributs.md#construction-et-lancement)
- Choix : Refuser le démarrage si la copie manque ou si ses sources/parents ont changé ; la copie reste une étape de build sans instanciation métier ni SQL. Conserver les avertissements non bloquants distincts des erreurs de configuration explicite.
- Pourquoi : L’utilisateur demande d’éviter un bug invisible quand l’IDE contourne le traitement Maven.
- Code : `VerificationCopieDemarrage` (`utils.copiecontraintes`).

### DTO-19 — MapStruct avec listes blanches et instance chargée
- Statut : actif
- Source : 2026-10-14 (session [01-2026-10-12.md, l. 1811](/home/h-delaplace/.local/state/cerveau-recette/sessions/01-2026-10-12.md#L1811)) ; commit `b9eb890` ; doc [docs/dto-mappers.md#mapstruct](../../docs/dto-mappers.md#mapstruct)
- Choix : Utiliser MapStruct, beans Spring injectés par constructeur, contextes de références et listes blanches. Remplacement/PATCH modifient l’instance chargée ; ID/version/dates/hachage ne sont pas des champs librement copiés.
- Pourquoi : L’utilisateur demande la bibliothèque de mapping avec les clés composées ; éviter la duplication tout en contrôlant les propriétés éditables.
- Code : `EntityDtoMapper`, `EntityReferences` (`api.mappers.commons`).

### DTO-20 — Références en ID et lecture de proxy sans chargement
- Statut : actif
- Source : 2026-10-22 (session [11-2026-10-22.md, l. 66](/home/h-delaplace/.local/state/cerveau-recette/sessions/11-2026-10-22.md#L66)) ; commit `c85104f` ; doc [docs/dto-mappers.md#mapstruct](../../docs/dto-mappers.md#mapstruct)
- Choix : Les relations simples sortent comme IDs ; lire l’ID d’un proxy sans l’initialiser. Dans l’autre sens, vérifier l’existence par select 1 avant getReference, dans la transaction.
- Pourquoi : Le périmètre DTO accepté représente les relations par IDs ; la vérification évite de repousser une référence absente à une erreur SQL.
- Code : `EntityReferenceMapper`, `JpaEntityReferences` (`api.mappers.commons`).
- Revenir dessus si : Le coût d’une requête par référence devient problématique ; ce contrôle ne prouve pas les droits.

### DTO-21 — READ_ONLY JSON distinct de la documentation
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 977](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L977)) ; commit `de68762` ; doc [docs/dto-mappers.md](../../docs/dto-mappers.md)
- Choix : Conserver les champs techniques serveur en lecture seule avec Jackson et les décrire ainsi dans OpenAPI ; une annotation Schema seule n’impose aucun filtrage JSON.
- Pourquoi : L’utilisateur demande de vérifier dates/archives en lecture ; préserver les valeurs produites par le serveur.

### DTO-22 — Required indépendant de nullable, défaut GlobalSchema
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 830](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L830)) ; commit `de68762` ; doc [docs/api.md#openapi-et-vérification](../../docs/api.md#openapi-et-vérification)
- Choix : GlobalSchema fixe seulement le défaut documentaire de présence ; le Schema local explicite prime. DtoModelResolver déduit la nullabilité séparément et utilise le format OpenAPI configuré, 3.0 ou 3.1.
- Pourquoi : L’utilisateur veut le principe défaut global/exceptions de ToString, sans que rendre un champ omissible autorise null.
- Code : `DtoModelResolver` (`controllers.config.openapi`).

### DTO-23 — Résolveur de nullabilité simple et récursif
- Statut : actif
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 675](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L675)) ; commit `de68762` ; doc [docs/audit-statique-2026-10-20.md#r04--nullabilité-openapi--contraintes-répétables-et-groupes](../../docs/audit-statique-2026-10-20.md#r04--nullabilité-openapi--contraintes-répétables-et-groupes)
- Choix : Détecter NotNull/NotBlank/NotEmpty et parcourir les contraintes composées via les annotations Constraint avec ensemble de types visités. Ne pas reconstruire le schéma propriété par propriété.
- Pourquoi : L’utilisateur refuse la complexité du second passage Swagger/Jackson et demande une petite récursion ciblée.
- Écarté : Injection Validator et correspondance Jackson dans un second traitement du schéma — ajout trop lourd, retiré à la demande utilisateur.
- Revenir dessus si : Validateurs personnalisés refusant null dans leur code, contraintes répétables ou groupes : le contrat actuel n’en garantit pas la déduction.

### DTO-24 — Schémas par contrat, sans stratégie ALWAYS ni Partial global
- Statut : actif
- Source : commit `de68762` ; doc [docs/api.md#openapi-et-vérification](../../docs/api.md#openapi-et-vérification)
- Choix : Conserver les schémas Lecture/Ecriture/Modification natifs ; le corps PATCH est directement le DTO de modification (plus de JsonNode depuis le 2026-11-10). Abandonner les schémas Partial fabriqués et la stratégie ALWAYS.
- Pourquoi : raison non documentée
- Écarté : Ancien schéma Partial et stratégie ALWAYS — mécanismes remplacés par les types distincts.

### DTO-25 — Ancien second passage Bean Validation vers Swagger
- Statut : remplacé par DTO-23
- Source : 2026-10-20 (session [05-2026-10-20.md, l. 553](/home/h-delaplace/.local/state/cerveau-recette/sessions/05-2026-10-20.md#L553)) ; commit `de68762`
- Choix : Un ajout avait injecté Validator et remappé les propriétés Jackson pour exploiter les descripteurs de contraintes composées. Il a été retiré.
- Pourquoi : L’utilisateur juge le code hors cadre, trop lourd et difficile à comprendre pour un simple support des annotations composées.


### DTO-26 — Annotations composées à la place de la copie
- Statut : abandonné
- Source : 2026-11-02 (déclaration de l'utilisateur ; essai fait dans une version antérieure du projet, perdue, donc sans commit ni session)
- Choix : Ne pas remplacer la copie des contraintes par des annotations Bean Validation composées (`@TitreRecette` = `@NotBlank` + `@Size`) posées sur l'entité et sur le DTO.
- Pourquoi : déjà essayé par l'utilisateur ; « ça créait du bazar et avait d'autres problèmes » (détails non documentés).
- Revenir dessus si : le copieur ASM devient un frein réel (build, compréhension) ; demander alors à l'utilisateur les problèmes rencontrés avant de reproposer.

### DTO-27 — Règles des listes dans l'entité, @Valid ajouté par le copieur
- Statut : actif
- Source : 2026-11-09 (session Claude Code, demande de l'utilisateur) ; non commité
- Choix : L'entité est seule cheffe des règles, listes comprises (`Recette` : `@NotNull`, `@Size(max)`, `List<@NotNull Ingredient>`). Le copieur copie les contraintes d'éléments et accepte `List<Ingredient>` → `List<IngredientRecetteDto>` si ce DTO porte `@CopieContraintes(Ingredient.class)`. Il ajoute `@Valid` à chaque niveau où un DTO copié doit être validé, y compris le niveau manquant si un `@Valid` manuel couvre seulement la propriété. Il produit `List<@Valid IngredientRecetteDto>` (forme recommandée par Hibernate Validator 9.1; `@Valid` sur la liste est déprécié, HV000271). Les DTO recette n'ont plus besoin d'`Exclude`, `@Size` ou `@Valid` manuel pour ces listes.
- Pourquoi : « le DTO ne fait pas les règles métier pures » ; il ne fait qu'assouplir (PATCH) ou ajouter un cas spécifique. L'utilisateur a validé l'ajout automatique de `@Valid` quand un niveau en manque pour éviter un oubli silencieux, sans annotation inutile dans l'entité.
- Écarté : mettre `@Valid` dans l'entité et le copier — sans effet pour l'entité (Hibernate ignore la cascade sur les associations, `HibernateTraversableResolver`, vérifié en 7.4.5), il n'aurait servi que de marqueur. `@Valid` écrit à la main — standard, mais oubli silencieux possible.
- Code : `MoteurCopieContraintes` (`correspondance`, `contraintesElements`, `validesAAjouter`), VERSION 8 ; `Recette`.
- Revenir dessus si : une contrainte non standard doit passer d'un type à son DTO (refusée au build aujourd'hui).

### DTO-28 — Include vers une autre classe, sur un élément, et règles de conteneur
- Statut : actif
- Source : 2026-11-09 (session Claude Code, demande de l'utilisateur) ; non commité
- Choix : `Include(source = Tag.class, sourceField = "nom")` prend la règle dans une autre classe ; placé dans les chevrons (`List<@CopieContraintes.Include(…) String>`, cible TYPE_USE), il vise chaque élément, comme Bean Validation (sourceField obligatoire). `@CopieContraintes` sans classe : seuls les Include avec `source` copient. Même conteneur, éléments différents (`List<RecetteTag>` → `List<String>`) : seules `@NotNull`, `@Null`, `@Size`, `@NotEmpty` passent, automatiquement. `Recette.tags` porte `@NotNull` + `@Size(max = 10)` ; les DTO recette n'ont plus de règle de tags écrite à la main.
- Pourquoi : même forme que Bean Validation (devant le champ = la liste, dans les chevrons = chaque élément) ; les règles des tags restent dans `Recette` et `Tag`.
- Écarté : plusieurs classes sources où « la première gagne » avec un avertissement — un même champ dans deux sources reste un blocage du build (pas de surprise, pas de code en plus). `@CopieContraintes.Elements` séparé — remplacé par Include dans les chevrons, plus proche de Bean Validation. Annotation explicite en plus sur la liste pour le lien Ingredient → IngredientRecetteDto — redit ce que le DTO de l'élément déclare déjà (comme MapStruct).
- Code : `CopieContraintes.Include` (`source`, TYPE_USE), `MoteurCopieContraintes` (`selectionsElements`, `contraintesIncluses`, `Niveau.CONTENEUR`, `sourcesIncluses` dans l'empreinte).
- Revenir dessus si : un Include d'élément sur un attribut hérité devient nécessaire (refusé au build aujourd'hui).

### DTO-29 — Chaînes d'entrée décrites sans @NotBlank
- Statut : actif
- Source : 2026-11-09 (session Claude Code, décision et implémentation) ; non commité
- Choix : Pour les textes d'entrée obligatoires concernés, employer `@NotNull`, `@Size(min = borne explicite, max = …)` et un `@Pattern` partagé pour documenter les règles dans OpenAPI; garder la borne métier existante (`titre` a un minimum de 3). Les champs facultatifs gardent leur nullabilité. `@NotBlank` reste sur les champs internes et mots de passe qui ne passent pas par ce schéma.
- Pourquoi : swagger-core #5339 laisse `minLength` à 0 lorsque `@Size` sans minimum écrase `@NotBlank`; `minLength` seul n'exclut pas une chaîne d'espaces. L'utilisateur préfère décrire précisément la règle au client, avec un commentaire court sur le contournement provisoire.
- Code : `Contraintes`, entités et DTO d'entrée.
