# Tests du backend — V2

## Suites présentes

| Suite | Objectif | Exécution depuis `back/recetteCuisine` |
|---|---|---|
| JUnit copieur | Bytecode, validation réelle, rapports, DevTools, Lombok et recompilation | `sh mvnw test -Pcopieur` |
| Harnais HTTP | Détecter les faux succès, préparation et transport, sans serveur | `python src/test/http/test_support.py` |
| Scénario métier | Statuts, contenu JSON, persistance observable, validation, rollback, droits | `bash src/test/http/scenario.sh 18080` |
| Authentification | Cookies, refresh/rejeu/logout, origine, Bearer et mots de passe bruts | `bash src/test/http/auth.sh 18080` |

`support.sh` fournit les assertions ; `contrats.sh` est sourcé par `scenario.sh`, pas exécuté seul. `ImagesDeTest.java` génère les images du scénario.

Le POM désactive les tests par défaut (`maven.test.skip=true`). `mvn test`/`verify` sans activation ne prouve pas qu'ils ont été exécutés. Le profil `copieur` active les tests Java de son package ; les scripts HTTP ne sont pas lancés par Maven.

## Verdict et diagnostic

Chaque assertion HTTP et métier compte séparément. `0` = succès, `1` = au moins un échec, `2` = préparation ou transport impossible. Les comptes sont créés dans le shell principal, pour conserver les compteurs. Les noms portent un suffixe propre à l'exécution.

Le harnais utilise curl avec délais maximums. Corps et en-têtes de la dernière requête sont conservés dans le dossier temporaire annoncé ; ils peuvent contenir des jetons de test. Les fichiers temporaires et les données créées ne sont pas effacés automatiquement. Ne pas publier ces traces brutes.

Les affichages descriptifs sont un diagnostic ; seules les assertions participent au verdict. Les contrôles HTTP d'inaccessibilité ne sont pas présentés comme une preuve de suppression physique SQL/disque.

## Isolation

Les scénarios écrivent des comptes, recettes, avis, tags, vues et images. Utiliser une instance dédiée, un schéma PostgreSQL unique et un dossier d'images distinct. Ne pas viser une instance utilisée manuellement.

Une compilation Maven exécute le copieur, qui peut actualiser les commentaires des DTO sources. Pour une intervention limitée à la documentation/tests, compiler une copie de travail temporaire plutôt que l'arbre applicatif original. Le jar de test doit être hors du `target/` surveillé par l'IDE du projet utilisateur.

Exemple de lancement d'un jar compilé dans cette copie, depuis son dossier temporaire (schéma neuf, secret de test indépendant) :

```sh
JWT_SECRET="$(openssl rand -base64 32)" java -jar target/recetteCuisine-0.0.1-SNAPSHOT.jar \
  --server.port=18080 \
  '--spring.datasource.url=jdbc:postgresql://localhost:5432/recette_cuisine?currentSchema=recette_tests_unique' \
  --spring.jpa.properties.hibernate.default_schema=recette_tests_unique \
  --spring.jpa.properties.hibernate.hbm2ddl.create_namespaces=true \
  --app.images.directory=/tmp/recette-tests-images-unique \
  --app.jeu-essai.enabled=false
```

Remplacer `unique` par un identifiant réellement nouveau. Le profil applicatif reste `create-drop` : les tables du schéma de test sont supprimées à l'arrêt normal. Les fichiers image et le schéma vide peuvent subsister.

## Couverture et limites

Les tests du copieur incluent désormais un exemple compilé avec Lombok, la suppression d'une règle source sans recompilation du DTO, le refus d'un record cible, l'absence d'écriture si le second DTO échoue et la stabilité conjointe rapport/bytecode.

Les scénarios HTTP vérifient notamment les listes filtrées/totaux, les agrégats, les collections PUT/PATCH, les limites max/max+1, les champs techniques protégés, un rollback après conflit d'ordre SQL et le gel avec plusieurs avis.

Restent à couvrir spécifiquement :

- Courses concurrentes déterministes : premier avis/édition, deux PATCH, purge/réutilisation de tag, références d'image/suppression.
- Purge physique des tags, cascades SQL et compensation disque/rollback (un 404 ne suffit pas).
- Expiration temporelle JWT/refresh, signature JWT et panne technique simulée dans les filtres.
- Schémas OpenAPI complets, toutes les contraintes et tous les champs de chaque DTO.
- Cas connus du copieur encore ouverts dans `src/main/java/cdad/projet/recettecuisine/utils/copiecontraintes/CAS-COPIEUR.md`, notamment les rapports sans source principale.

Le double POST de vue lancé en parallèle est un test de fumée concurrent, pas une preuve de chevauchement déterministe des transactions. Aucun pourcentage de couverture n'est déduit du nombre d'assertions.

Les anciens chiffres et classes de tests d'octobre concernent la V1. Les commandes ci-dessus permettent une nouvelle vérification.
