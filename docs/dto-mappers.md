# DTO, mapping et validation — V2

État relu le 10 novembre 2026. DTO sous `api/dtos/`, mappers sous `api/mappers/`.

## Contrats indépendants

Chaque ressource expose seulement les contrats utiles : lecture, écriture complète POST/PUT, modification PATCH. Recette distingue résumé et détail complet. Les champs métier restent déclarés explicitement, sans parent métier `CommunDto`.

`DtoBase` porte l'ID et hérite de la version technique. L'ID est en lecture seule JSON ; **la version peut être envoyée en PUT/PATCH** pour détecter un formulaire périmé. Elle n'est pas recopiée dans l'entité par les mappers.

Les contraintes métier proviennent des entités via `@CopieContraintes`. Les exceptions explicites restent locales (`Include`, `Exclude`, famille de contrainte redéfinie). Tous les identifiants reçus ou renvoyés (image, recette, personne, éléments) portent `@IdPlausible` (> 0, sinon 400 avant toute requête SQL).
`@GlobalSchema(requiredMode = NOT_REQUIRED)` rend les champs PATCH omissibles dans OpenAPI, sans changer leur nullabilité métier.

## Validation des entrées

- POST/PUT : `@Valid` sur le DTO complet.
- PATCH : `@Valid` aussi, sur un DTO `DtoModification` (interface `SuiviPresenceChamps`) qui retient les champs présents dans le JSON. Trois pièces lisent cette liste :
  - `api/jackson/SuiviPresenceChampsJackson` : inscrit chaque champ lu (null compris) ;
  - `api/config/ValidationConfiguration` (`TraversableResolver`) : seuls les champs présents sont validés ; les autres objets (POST/PUT, éléments de liste, entités) comme avant ;
  - `api/mappers/commons/ConditionsPatch` (`@Condition`, dans `DtoMapperConfig`) + `IGNORE` sur chaque `patch` : seuls les champs présents sont recopiés ; null envoyé = effacé.
- Validation avant chargement de la ressource ; règles de service et validation JPA restent distinctes. Adresses d'erreur préparées par Spring, identiques à POST/PUT (`tags[1]`).
- `TexteNettoye` normalise les textes JSON avant validation. `@TexteBrut` préserve notamment les mots de passe. Les champs inconnus suivent la politique Jackson courante, ils ne deviennent pas des champs éditables.

## Mappers

MapStruct génère les implémentations à la compilation. Les méthodes d'écriture utilisent une liste blanche (`@BeanMapping(ignoreByDefault=true)` et `@ChampsEditables`). ID, version, auteur et dates techniques ne sont pas remplacés par le client.

`RecetteMapper.toContenu` transforme les listes reçues en nouveaux enfants. Le service remplace intégralement les listes fournies ; il ne fusionne pas par ID. Le DTO PATCH laisse les listes absentes à null ; le DTO d'écriture les initialise vides. Les contraintes rejettent un null explicitement envoyé.

`toResumeDto` n'expose pas les collections ; `toDto` expose le détail. Ce mapping est appelé dans le contrôleur après le service, pas garanti dans sa transaction.

Les références sont assemblées par `JpaEntityReferences` dans la transaction ; une référence inexistante donne 404. Les droits d'utilisation d'une image sont contrôlés par le service. Lire une image et avoir le droit de l'affecter sont deux autorisations différentes.

## Sorties sensibles

- `PersonneLectureDto` : profil public sans mail ni mot de passe.
- `PersonneCompteDto` : mail du compte courant via `auth/me/`.
- `PersonneInscriptionDto` : mot de passe brut en écriture seule ; hachage assuré par le service.
- `ImgLectureDto` : métadonnées publiques autorisées, dont `utilisee` ; pas de clé disque. Pas de DTO d'écriture JSON d'image.
- Aucun champ d'archivage actuel ; gel de recette lié aux avis, pas à `datePublication`.

Sources générées : `target/generated-sources/annotations`, jamais à modifier directement.
Voir [contrat API](api.md), [copieur](copie-contraintes.md) et [tests](tests.md).
