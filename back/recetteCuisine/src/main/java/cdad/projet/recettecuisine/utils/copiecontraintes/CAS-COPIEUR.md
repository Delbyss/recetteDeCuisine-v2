# Copieur de contraintes : cas couverts, cas à reprendre, code à nettoyer

État au 2026-11-10 (moteur version 8, 54 tests : `sh mvnw test -Pcopieur`).
Avant de retoucher le copieur : relire le tableau 1 (la logique à respecter), puis vérifier que chaque ligne reste vraie.

Abréviations des tests : **CC** = `CopieContraintesTest`, **CG** = `CopieParGetterTest`, **RC** = `RapportCopieTest`, **CR** = `CompilationReloadTest`, **CY** = `CopieCycleCompilationTest`.

---

## 1. Cas qui fonctionnent (logique de référence)

### Base

| # | Cas | Exemple | Résultat | Test |
|---|---|---|---|---|
| 1 | Même nom, même type | `@NotNull @Size titre` → `String titre` | Contraintes copiées | CC `copiesConstraintsAndInheritedGenericTypes…` |
| 2 | Générique hérité | `Base<T> { @NotNull T id }`, `Source extends Base<Long>` → `Long id` | `T` résolu en `Long`, copié | idem |
| 3 | Attribut source absent du DTO | `volontairementAbsent` | Ignoré, listé dans le rapport | idem |
| 4 | Attribut DTO sans source | `Long auteurId` | Rien copié, listé dans le rapport | idem |
| 5 | Seules les contraintes passent | `@JsonProperty`, `@Column`, `@Valid` de la source | Pas copiés | CC `copiesOnlyConstraints…`, `supportsRecordSources…` |
| 6 | Source record, contrainte perso (`@Constraint`) | `record Source(@MaRegle String x)` | Copiée | CC `supportsRecordSources…` |
| 7 | Règle locale | DTO `@Size(max = 100) description` | Remplace **toute la famille** `@Size` copiée | CC `localRulesReplaceCopiedRules…` |
| 8 | Répétables | deux `@Size` source | Copiés ensemble dans `@Size.List`, filtrés comme une famille | CC `repeatableConstraints…`, `filtersRepeatableConstraints…` |
| 9 | Renommage | `@Include(sourceField = "auteur", only = NotNull.class) Long auteurId` | Seule `@NotNull` de `auteur` | CC `renamedRelationsCopyNullability…` |
| 10 | `only` / `except` | `@Include(except = {NotNull.class, Size.class})` | Filtre par famille | CC `copiesOnlyConstraintsAndAllowsSeveralExplicitExclusions`, `explicitExceptionsAndLocalOverrides…` |
| 11 | `Exclude` | `@Exclude Long id` | Rien copié, règles locales gardées | CC `localRulesReplaceCopiedRules…`, `missingIncludeSource…UnknownExcludedFieldsAreReported` |
| 12 | Mode explicite | `onlyExplicitlyIncluded = true` | Seuls les `@Include` reçoivent | CC `explicitModeCopiesOnlyIncludedFields…` |
| 13 | Type différent | `Recette recette` → `Long recetteId` | `Include` obligatoire, seules `@NotNull`/`@Null` passent | CC `rejectsDuplicateSourcesAndImplicitTypeChanges`, `rejectsContradictorySelections…` |

### Erreurs de configuration (le build échoue)

| # | Cas | Test |
|---|---|---|
| 14 | `sourceField` introuvable | CC `missingIncludeSourceFailsBeforeWriting…` |
| 15 | `Include` + `Exclude`, ou `only` + `except` | CC `rejectsContradictorySelections…`, CG `refuseIncludeEtExcludeContradictoires…` |
| 16 | `Include`/`Exclude` sur un setter, un champ statique… | CC `rejectsUnsupportedIncludeMembers…` |
| 17 | Même nom dans deux sources | CC `rejectsDuplicateSources…` |
| 18 | DTO `record` (doit être une classe mutable) | CY `refuseUnRecordCibleSansEcrireSaClasseNiSonSource` (rien n'est écrit) |

### Getters (comme Bean Validation)

| # | Cas | Exemple | Résultat | Test |
|---|---|---|---|---|
| 19 | Reconnaissance du getter | `getX()`, `isX()`/`hasX()` en `boolean` primitif | Mêmes règles qu'Hibernate Validator | CG `reconnaitLesGettersCommeHibernateValidator` |
| 20 | Source : champ + getters | `@NotNull nom` + `@Size getNom()` | Les règles **s'additionnent** | CG `cumuleAttributEtGetters…` |
| 21 | Même règle non répétable, valeurs différentes | `@Perso(v = 1)` champ, `@Perso(v = 2)` getter | Refusé | CG `refuseUneContrainteNonRepetable…` |
| 22 | Getter sans champ, règle seulement dans `<>` | `List<@NotNull String> getTags()` | Copiée | CC `getterWithoutFieldWhoseOnlyRuleIsOnElements…` |
| 23 | Règles sur une interface | `interface Nomme<T> { @NotBlank String getNom(); }` | Copiées, génériques résolus, interface dans l'empreinte ; getter d'interface sans règle ignoré | CC `interfaceGetterRulesAreCopied…` |
| 24 | DTO sans champ, seulement un getter | `getTitre()` | Règles posées sur le getter, message `(i)` | CG `copieSurLeGetterRedefini…` |
| 25 | Attribut hérité d'un parent partagé (`DtoBase.id`) | Source avec une règle sur `id` | Le parent n'est **jamais** modifié ; le build échoue et propose de redéfinir le getter dans l'enfant | CC `inheritedDtoAttributesAreCounted…`, `rejectsSourceSpecificCopyIntoASharedParent…`, CG `bloqueUnAttributHeriteSansGetter…` |
| 26 | Getter redéfini dans l'enfant | `@Override getId()` | Reçoit la règle ; `Exclude` ou règle locale possibles | CC `overriddenGetterReceivesConstraints…`, CG `excludeSurLeGetter…`, `uneRegleLocaleSurLeGetter…` |

### Listes et éléments

| # | Cas | Exemple | Résultat | Test |
|---|---|---|---|---|
| 27 | Liste de DTO copiés | `@Size List<@NotNull Ingredient>` → `List<IngredientDto>` (`IngredientDto` a `@CopieContraintes(Ingredient.class)`) | `@Size`, `@NotNull`, élément `@NotNull` et `List<@Valid IngredientDto>` | CC `listOfCopiedDtosReceivesListRules…` |
| 28 | Mêmes éléments | `List<@NotNull @Size(max=3) String>` → `List<String>` | Règles d'élément copiées, remplaçables localement (`List<@Size(max=9) String>`) | CC `sameTypeElementRulesAreCopied…` |
| 29 | `@Valid` seulement pour un DTO copié | `List<LibreDto>` (sans `@CopieContraintes`) | Pas de `@Valid` deviné ; jamais deux `@Valid` | CC `validIsAddedOnlyForCopiedDtos…` |
| 30 | `@Valid` écrit sur la propriété | `@Valid List<List<ItemDto>>` | Ne couvre que le 1er niveau : le copieur ajoute `List<List<@Valid ItemDto>>`. `Map` : valeurs couvertes, `@Valid` ajouté sur les clés | CC `validWrittenOnThePropertyDoesNotPreventDeeperCascades` |
| 31 | Contrainte perso entre un type et son DTO copié | `@MaRegle Ingredient` → `IngredientDto` | Refusée (seules les standard passent) | CC `rejectsCustomConstraintsBetween…` |
| 32 | Même conteneur, éléments différents | `@Size List<RecetteTag>` → `List<String>` | Seules `@NotNull`, `@Null`, `@Size`, `@NotEmpty` passent | CC `elementIncludeCopiesAnotherClass…`, `rejectsInvalidElementIncludes…` |
| 33 | `Include` dans les chevrons | `List<@Include(source = Tag.class, sourceField = "nom") String>` | Chaque `String` reçoit les règles de `Tag.nom` ; la liste garde celles de `Recette.tags` | CC `elementIncludeCopiesAnotherClass…` |
| 34 | `@CopieContraintes` sans classe | `@Include(source = Personne.class, sourceField = "mail")` | Seuls les `Include` qui nomment leur classe copient | CC `withoutSourceClassesOnlyIncludesNamingTheirClass…` |
| 35 | `Include` d'élément invalide | `Exclude` + `Include` d'élément, sans `sourceField`, champ absent | Refusé | CC `rejectsInvalidElementIncludes…` |

### Build, démarrage, rapport

| # | Cas | Résultat | Test |
|---|---|---|---|
| 36 | Deux passages | Même bytecode (idempotent) | CC (plusieurs tests) |
| 37 | Règle source modifiée puis recompilation | Anciennes copies retirées (`MarqueurMembreCopie`) et remplacées | CC `repeatedBuildReplacesOldCopies…` |
| 38 | Démarrage | DTO non traité, ancienne version du moteur ou source modifiée sans recopie (empreinte, y compris les classes de `Include(source = …)` et les interfaces) → refus | CC `verifierRejectsAnUnprocessedDto…`, `elementIncludeCopiesAnotherClass…`, `interfaceGetterRules…` |
| 39 | Rapport en bas du DTO | Remplacé sans s'accumuler ; commentaires perso et marqueurs modifiés jamais supprimés | RC (tous) |
| 40 | Devtools | Attend les classes traitées ; build identique ignoré | CR (tous) |
| 41 | DTO avec getters/setters Lombok | Copie et validation réelle comme sans Lombok | CY `valideUnDtoAvecDesGettersEtSettersGeneresParLombok` |
| 42 | Erreur dans un DTO parmi plusieurs | Aucun résultat écrit, même pour les DTO valides | CY `uneErreurDansLeSecondDtoNecritAucunDesResultatsPrepares` |

---

## 2. Cas qui posent encore problème (absents du projet aujourd'hui)

Source : revue GPT du 2026-11-09, vérifiée. Les points 1, 2 et 3 de cette revue sont corrigés (lignes 22, 23 et 30 ci-dessus).

### À corriger en premier

| # | Cas | Exemple | Ce qui se passe | Correction prévue |
|---|---|---|---|---|
| A | Rapport non idempotent (revue n° 12) | `@CopieContraintes` sans classe ; getter qui reçoit une règle d'élément | `RapportCopie.knownBody` ne reconnaît pas `Source : ` vide ni `élément @NotNull` : un nouveau rapport s'ajoute à chaque build | Reconnaître tous les formats produits |
| B | Message trompeur (n° 14) | `@CopieContraintes(Vide.class)` + `@Include(sourceField = "nom")` | Dit « aucune classe » au lieu de « nom introuvable » | Distinguer « pas de classe » et « classe sans propriété » |
| C | Empreinte incomplète (n° 11) | Retirer `@CopieContraintes(Item.class)` de `ItemDto` et recompiler seulement `ItemDto` | Le DTO parent garde son `@Valid` et le démarrage ne voit rien | Mettre dans l'empreinte la config des DTO d'éléments consultés |
| D | Répétables d'élément champ + getter (n° 6) | Champ `List<@Size(max=8) String>` et getter `List<@Size(max=8) String>` | Refusé (« valeurs différentes ») au lieu d'être fusionné | Réutiliser `fusionner()` par chemin |
| E | Contrôle au démarrage incomplet | Règle d'élément attendue sur le champ, trouvée sur le getter | Le contrôle ne compare pas `typeRef` (champ ou retour du getter) | Ajouter `typeRef` à la clé vérifiée |

### Refuser clairement (cas rares, mieux vaut un message qu'un résultat faux)

| # | Cas | Exemple | Ce qui se passe |
|---|---|---|---|
| G | Classe imbriquée (n° 4) | `List<Outer.@NotNull Inner>` | Règle ignorée sans message |
| H | Champ et getter de types différents (n° 5) | `Long nom` + `@NotBlank String getNom()` | Fusionnés : le DTO reçoit `@NotBlank` sur un `Long` et plante à la validation |
| I | DTO qui s'inclut lui-même (n° 9) | `List<@Include(source = Dto.class, …) String>` dans `Dto` | Deux builds donnent deux bytecodes différents ; refus au démarrage |

### Plus tard (rares)

| # | Cas | Exemple | Ce qui se passe |
|---|---|---|---|
| J | Règle locale héritée + getter redéfini (n° 7) | Parent DTO `@Size(max=10) nom`, enfant redéfinit `getNom()`, source `@Size(max=3)` | La règle source s'ajoute sur le getter : `"12345"` refusé malgré la règle locale |
| K | Retour plus précis dans l'enfant (n° 8) | Parent `Object getNom()`, enfant `String getNom()` | Build refusé à tort (« Object → String ») |
| L | Ordre du lanceur (n° 10) | `ADto` copie `ZSource`, elle-même un DTO copié | `ADto` peut être traité avant `ZSource` : copie incomplète |
| M | Getter générique avec `throws E` (n° 13) | `<E extends Exception> String getNom() throws E` | Build refusé à tort |
| N | Message d'aide faux (n° 15) | Parent avec `protected Long id` sans getter | Le message propose un `@Override getId()` qui ne compile pas |
| O | `Include` d'élément visant une liste (soupçon) | `List<@Include(sourceField = "tags") List<String>>` | La règle de la liste passe, celles de ses éléments sont perdues |
| P | Règles sur l'interface **du DTO** (constat du 2026-11-09) | `RecetteContenuDto` avec `@Size getTags()` | Hibernate l'applique, mais le copieur ne la voit pas comme règle locale : elle s'ajoute à la règle copiée au lieu de la remplacer |

---

## 3. Code mort, sale ou améliorable

Source : revue GPT du 2026-11-09 (lecture seule) + relecture. Lignes = état au 2026-11-09. Aucun de ces points ne change le comportement.

### Découpage et duplication (prioritaire avant d'ajouter des fonctions)

| # | Où | Constat | Proposition |
|---|---|---|---|
| Q1 | `MoteurCopieContraintes.copier` (l. 86, ~90 lignes) | Fait tout : préparation, propriétés héritées, propriétés propres, `Include` d'éléments, rapport, tampon | Découper : `preparerCopie`, `verifierProprietesHeritees`, `copierPropriete`, `copierInclusionsElements`, `poserTampon` |
| Q2 | `copier` l. 97-103 et `empreinte` l. 184-189 | L'empreinte est calculée **deux fois** avec la même suite d'appels : si l'une change sans l'autre, le démarrage refuse à tort ou laisse passer (c'est la cause du cas C) | Une seule méthode `empreinte(ClassNode dto, sources)` appelée des deux côtés |
| Q3 | `collect` l. 274 et `collectInterface` l. 304 | Boucle sur les interfaces copiée-collée (ajoutée le 2026-11-09) | Extraire `collecterInterfaces(...)` |
| Q4 | `contraintesACopier` l. 477 et `contraintesIncluses` l. 632 | Même filtre (`accepts && !local.contains && contrainte`) puis `fusionner` | Extraire `selectionnerContraintes(source, selection, famillesLocales)` |
| Q5 | `poser` l. 811 | Pour chaque annotation : ajout au membre, au marqueur et à `expected`, répété 3 fois | `poserSurMembre` / `poserSurElement`, qui enregistrent aussi l'attendu (évite un oubli entre posé et vérifié) |
| Q6 | `VerificationCopieDemarrage.verifier` l. 35, branches l. 64 et 71 | Mélange tampon, empreinte, décodage et réflexion ; relit à la main les 4 listes d'annotations déjà fournies par `ProprieteBean.Membre` | Extraire `verifierTampon`, `verifierEmpreinte`, `verifierAnnotationAttendue` ; réutiliser `Membre` |
| Q7 | `LanceurCopieContraintes.traiter` l. 39 | Liste, trie, transforme, construit le rapport et écrit | `listerClassesOrdonnees`, `preparerDto`, `construireRapport`, `ecrireResultats` |
| Q8 | `ProprieteBean.Membre.liste` / `listeTypes` | Même création de liste vide répétée 4 fois (champ ou getter, visible ou non) | Une petite méthode commune |

### Code inutilisé ou redondant (pas du code mort)

**Code mort** = code dont la fonction a été remplacée ailleurs et qui ne sert donc plus à rien : à supprimer.
**Code inutilisé** = rien ne l'a remplacé, il peut resservir : à garder sauf décision contraire.
Au 2026-11-09, aucun code mort trouvé (vérifié par recherche dans `src/`).

| # | Où | Constat | Avis |
|---|---|---|---|
| M1 | `GetterBeanValidation.estGetter(MethodNode)` l. 36 | Jamais appelée | **Garder** : fait partie de la mini-bibliothèque des getters |
| M2 | `MoteurCopieContraintes.types(…, defaults)` l. 933 | Les 3 appels passent `List.of()` | Garder ; simplifiable si on veut |
| M3 | `descriptors` l. 430 : `if (annotation == null)` | Jamais vrai aujourd'hui | Garder : protection si un nouvel appel passe `null` |
| M4 | `copier` l. 168 : `if (dto.visibleAnnotations == null)` | Jamais vrai aujourd'hui | Garder : même raison |
| M5 | `copier` l. 175 : `added.stream().distinct()` | Chaque propriété n'est ajoutée qu'une fois | Simplifiable : `List.copyOf(added)` |
| M6 | `VerificationCopieDemarrage` l. 88 et 91 | Même recherche `find(visible, descriptor)` faite deux fois | Simplifiable : calculer une fois |

### Nommage et documentation

| # | Où | Constat | Proposition |
|---|---|---|---|
| N1 | Tout le paquet | Français et anglais mélangés : `family`, `clearCopied`, `safe`, `combine`, `declared`, `added`, `expected`, `reader`, `STANDARD_CONSTRAINTS`, `RapportCopie.START`/`refresh()` ; tests anglais dans CC, français dans CG | Tout en français (`famille`, `retirerCopies`, `listeOuVide`, `reunir`…) — à faire en une passe, avant la sortie sur Git |
| N2 | `MoteurCopieContraintes` l. 54 | `java.util.regex.Pattern` écrit en entier | Simple `import` |
| N3 | Javadoc `CopieContraintes.Include` l. 71 | Dit « getter redéfini d'attribut hérité » alors que tout getter est accepté | « attribut, getter reconnu par Bean Validation ou élément » |
| N4 | Javadoc `CopieContraintes` l. 51 | « si la source donne une règle à un attribut hérité, le build échoue » : faux si les règles locales couvrent déjà tout | Préciser « s'il reste une règle à poser » |
| N5 | Javadoc de `CopieContraintesTest` l. 14 | Dit que les cas getters sont dans CG, alors que plusieurs sont dans CC | Mettre à jour ou regrouper les tests par thème |
| N6 | `RapportCopie` l. 51 et 112 | États du lecteur codés en `int` (0 à 4) | `enum EtatLexical` |

### Tests

| # | Où | Constat | Proposition |
|---|---|---|---|
| T1 | CC (plusieurs tests) | Vérification d'idempotence recopiée (`readAllBytes`, `process`, `assertArrayEquals`) | `verifierIdempotence("Dto")` dans `CompilationFixture` |
| T2 | CC `rejectsInvalidElementIncludes…` | Deux tableaux parallèles DTO / message | Test paramétré avec des couples |
| T3 | CR `unchangedReportsDoNotTouchSources…` | Deux comportements dans un seul test | Séparer en deux |
