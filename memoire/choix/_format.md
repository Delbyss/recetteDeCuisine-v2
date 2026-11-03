# Format des fiches de choix (pour qui écrit, pas à charger)

But : retrouver vite **les choix faits, leurs raisons et les alternatives écartées**, pour ne pas reboucler sur les mêmes idées. Ce n'est pas un historique : git (`git log`, `git show <hash>`) garde l'historique du code.

## Règles
- Un fichier par domaine (`choix/<domaine>.md`), résumé de 2–3 lignes en tête, puis une entrée par choix.
- L'index `choix/INDEX.md` liste chaque choix sur **une ligne** (ID, choix, statut). Il doit suffire pour savoir si un sujet a déjà été tranché.
- Seulement des faits sourcés (session OpenCode datée, doc, commit). Raison inconnue → écrire « raison non documentée ». Ne rien inventer.
- Un choix remplacé reste, avec le statut `remplacé par <ID>` : c'est ce qui évite de reproposer l'ancienne solution.
- Pas de blocs de code, sauf une ligne de signature quand elle est essentielle. Pointer la classe et le commit.
- Les contrats détaillés (routes, champs) restent dans `docs/` : y renvoyer, ne pas les recopier.

## Modèle d'entrée
```
### SVC-03 — Titre court
- Statut : actif | remplacé par XXX-nn | différé | abandonné | à arbitrer
- Source : 2026-10-20 (session) ; commit `abc1234` | non commité ; doc `docs/x.md#section`
- Choix : ce qui a été décidé.
- Pourquoi : la raison donnée.
- Écarté : alternative — raison du rejet (seulement si documenté).
- Code : `NomClasse` (package court).
- Revenir dessus si : condition éventuelle.
```
