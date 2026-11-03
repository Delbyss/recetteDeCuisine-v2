# Cerveau du projet — ranger et compresser (tâche du soir)

Lancé automatiquement à 18 h (`~/.local/bin/cerveau-ranger`, timer systemd utilisateur) ou à la demande (« range le cerveau »). Comme le sommeil : trier la journée, garder l'utile, compresser, oublier le reste.

## Entrées
- Discussions du jour (Claude Code + OpenCode) extraites par le script dans un fichier hors dépôt (chemin donné dans la consigne).
- `git log --since` du jour et `git status` (ce qui a réellement changé).
- Le cerveau actuel : `LIRE.md`, `preferences.md`, `actuel/`, `choix/INDEX.md`, `temporaire/`.

## Procédure
1. **Trier la journée** : décisions prises (avec raison et alternatives écartées), idées refusées, tâches terminées, nouvelles tâches/problèmes constatés, préférences exprimées. Ignorer les essais abandonnés sans décision et le bavardage.
2. **choix/** : ajouter/mettre à jour les entrées selon `choix/_format.md` dans le bon domaine ; un choix remplacé garde son entrée avec `remplacé par <ID>`. Mettre à jour `choix/INDEX.md` (une ligne par choix, « À ne pas reproposer »). Nouveau domaine si aucun ne convient.
3. **actuel/** : mettre à jour l'état daté ; une tâche terminée sort de `actuel/` (son résultat durable va dans `choix/`). Nouvelles tâches/réflexions ajoutées. `actuel/INDEX.md` reste ≤ 40 lignes.
4. **preferences.md** : seulement une préférence durable clairement exprimée par l'utilisateur.
5. **temporaire/** : `jour/` = brouillons ; supprimer les brouillons de plus de 7 jours après en avoir extrait l'utile. `notes/` : retirer de l'index (et supprimer) les notes obsolètes.
6. **Compresser** : fusionner les doublons, remplacer l'obsolète, raccourcir sans perdre de raison ni d'alternative écartée. Fichier > 300 lignes → découper par sous-domaine. Jamais > 2000 lignes.
7. **Rapport** : écrire `temporaire/jour/AAAA-MM-JJ-rangement.md` (≤ 30 lignes) : fichiers modifiés, choix ajoutés, tâches closes/ouvertes, doutes à faire confirmer.

## Règles
- Uniquement des faits présents dans les sources ; une raison inconnue s'écrit « raison non documentée ». Une proposition de l'IA n'est un choix que si l'utilisateur l'a validée ou si elle est implémentée.
- Ne modifier que `memoire/` (sauf `old/`). Pas de code, pas de commit.
- Rien d'utile aujourd'hui → ne rien écrire (pas de rapport vide).
- Pas de secrets ni de données personnelles.
