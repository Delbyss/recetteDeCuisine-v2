# Outils et commandes (2026-11-03)

- Compiler : `cd back/recetteCuisine && sh mvnw -q process-classes` (`compile` seul ne lance PAS la copie d'annotations ni la mise à jour des rapports DTO). Tests désactivés par défaut (même `mvn test`) ; à lancer seulement si besoin : `sh mvnw test -Pcopieur` (copieur, 39 doivent passer) ou `-Pguide` (tests de Old : erreurs de compilation = oublis de la V2). Journaliser dans un `.log` et lire le résumé (`grep -E 'Tests run:|BUILD'`).
- Lancer l'app : `docker compose up -d --wait` à la racine puis `sh mvnw spring-boot:run` ; `.env` avec `JWT_SECRET` (voir README).
- Délégation GPT : `gpt-delegue [-w] [-C dir] [-e low|medium|high] "consigne"` → seule la réponse finale revient ; journal dans `/tmp/gpt-delegue/`. ~3–5 k tokens GPT pour une petite question. Toujours vérifier ses écritures (`git diff`).
- Anciennes sessions OpenCode : `~/.local/share/opencode/opencode.db` (tables `session_v2`, `session_message` ; type user/assistant, texte dans `data` JSON). Sessions Claude : `~/.claude/projects/*/*.jsonl`.
- Extraction des discussions d'un jour : `cerveau-extraire-jour [AAAA-MM-JJ] > fichier`.
