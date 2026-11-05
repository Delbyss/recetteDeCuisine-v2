# Outils et commandes du projet (mis à jour 2026-11-04)

- Compiler les générations nécessaires : `cd back/recetteCuisine && sh mvnw -q process-classes` (`compile` seul ne lance pas la copie d’annotations ni la mise à jour des rapports DTO).
- Tests : quand utiles selon OUT-26, lancer `sh mvnw test -Pcopieur` depuis `back/recetteCuisine`. Le profil copieur et ses tests sont conservés ; l’ancien profil `-Pguide` a été supprimé.
- Scénario HTTP courant : `bash src/test/http/scenario.sh [port]` depuis `back/recetteCuisine` ; port par défaut 8080. Les images sont générées par `ImagesDeTest.java`. Résultat 125/125 rapporté le 04/11, non relancé pendant le rangement.
- PostgreSQL : `docker compose up -d --wait` à la racine ; `.env` avec `JWT_SECRET` (voir README). Lancer l’application depuis `back/recetteCuisine` pour charger `.env`.
- Piège VS Code : l’extension Java peut réécrire `target/classes`. Pour un lancement isolé, `sh mvnw -q clean package -DskipTests`, copier le JAR hors de `target/`, puis lancer `java -jar` depuis `back/recetteCuisine`.
- Délégation : `gpt-delegue [-w] [-C dir] [-e low|medium|high] "consigne"`; journal dans `/tmp/gpt-delegue/`. Vérifier toute écriture dans `git diff`.
- Discussions : Claude `~/.claude/projects/*/*.jsonl` ; OpenCode `~/.local/share/opencode/opencode.db`. Extraction du jour : `cerveau-extraire-jour [AAAA-MM-JJ] > fichier`.
