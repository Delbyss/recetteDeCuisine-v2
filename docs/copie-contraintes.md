# Copie des contraintes (`utils/copiecontraintes`)

Le détail est dans la Javadoc, à commencer par `CopieContraintes`.

## 1. Rôle et utilisation

Les règles de validation (`@NotNull`, `@Size`…) ne s'écrivent qu'une fois, dans l'entité.
`@CopieContraintes(Entite.class)` les recopie dans le DTO, ce qui donne une seule source de vérité.

```java
@CopieContraintes(Recette.class)
public class RecetteEcritureDto extends DtoBase {
    private String titre;                        // contraintes de Recette.titre
    @Size(max = 100) private String description; // la règle locale remplace la famille @Size
    @CopieContraintes.Exclude private Long id;   // rien n'est copié
}
```

- La correspondance se fait par nom et type. `@CopieContraintes.Include(sourceField, only, except)` permet de l'affiner.
- Comme en Bean Validation, une règle peut être posée sur l'attribut **ou sur le getter** (`get`/`is`/`has`).
  Côté entité, les deux s'additionnent, héritage compris. Côté DTO, la copie va sur l'attribut, sinon sur le getter.
- Cas particulier : un attribut hérité d'un parent DTO partagé (`DtoBase`) n'est jamais modifié. Si l'entité
  lui donne une règle, le build échoue et indique quel getter redéfinir dans le DTO enfant.
- **Une règle propre au DTO s'écrit dans le DTO.** Exemple : un mot de passe en clair. L'entité ne stocke
  que le hash, donc la règle de force (longueur, majuscule, chiffre…) va dans le DTO ou le service.
- La copie se fait dans le bytecode, pas dans le source. L'IDE ne la voit pas. Toute erreur de configuration fait échouer le build.
- Lancer `sh mvnw process-classes` (ou `spring-boot:run`) : une compilation IDE seule n'applique pas la copie,
  et l'application refuse alors de démarrer.

## 2. Architecture

```text
mvn process-classes
  └─ LanceurCopieContraintes      (main, lancé par pom.xml après javac)
       ├─ pour chaque .class annotée @CopieContraintes :
       │    MoteurCopieContraintes.copier()   lit DTO + entité (ASM), copie les contraintes
       │      ├─ ProprieteBean / GetterBeanValidation : propriété = attribut + getters (règle Hibernate Validator)
       │      ├─ pose MarqueurMembreCopie     sur chaque membre : « ces annotations sont copiées »
       │      └─ pose TamponCopieDto          sur la classe : version + empreinte + liste attendue
       ├─ RapportCopie.refresh()      commentaire de rapport en bas du .java du DTO
       └─ écrit tout, puis .reloadtrigger (DevTools)

Démarrage Spring
  └─ VerificationCopieDemarrage   relit TamponCopieDto, recalcule l'empreinte
                                  (MoteurCopieContraintes.empreinte) → refuse le démarrage si écart
```

| Fichier | Rôle |
|---|---|
| `CopieContraintes` | Annotation publique, la seule utilisée dans les DTO |
| `LanceurCopieContraintes` | Point d'entrée Maven ; parcourt, orchestre, écrit |
| `MoteurCopieContraintes` | Transformation ASM d'un DTO |
| `ProprieteBean` | Une propriété : attribut et/ou getters qui la déclarent |
| `GetterBeanValidation` | Reconnaît un getter comme Hibernate Validator (`get`/`is`/`has`) |
| `MarqueurMembreCopie` | Interne : annotations copiées sur un membre (retirées au passage suivant) |
| `TamponCopieDto` | Interne : preuve de copie sur la classe, relue au démarrage |
| `RapportCopie` | Rapport en commentaire dans le source du DTO |
| `VerificationCopieDemarrage` | Garde-fou au démarrage |

Tests : `sh mvnw test -Pcopieur` (désactivés par défaut). `CopieContraintesTest`, `RapportCopieTest` et
`CompilationReloadTest` viennent de Old ; `CopieParGetterTest` couvre les cas des getters.
