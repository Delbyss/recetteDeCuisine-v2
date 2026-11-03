# Cerveau du projet — comment lire

Point d'entrée unique. **Charger peu** : un index, puis seulement la fiche utile.

## Les boîtes
| Boîte | Rôle | Quand la lire |
|---|---|---|
| `preferences.md` | Préférences et façon de travailler de l'utilisateur | Début de session (court) |
| `actuel/` | Présent : objectif, tâches ouvertes, problèmes constatés, réflexions en cours | Début de session : `actuel/INDEX.md` seulement |
| `choix/` | Historique des **choix** (pourquoi, alternatives écartées), par domaine | Quand on touche une partie existante ou qu'on débat d'une solution |
| `temporaire/` | Espace de Claude : notes utiles (`notes/`) et brouillon du jour (`jour/`) | `temporaire/INDEX.md` si besoin |
| `old/` | Anciennes versions archivées | Jamais par défaut |

## Ordre de lecture
1. Début de session : `preferences.md` + `actuel/INDEX.md`. S'il existe un rapport de rangement récent dans `temporaire/jour/`, le survoler (contrôle du travail de la nuit).
2. Tâche sur une partie existante (ex. « je n'aime pas le fonctionnement des services ») : `choix/INDEX.md`, puis le seul fichier de domaine concerné. Pour revoir le code d'un choix : `git show <hash>` cité dans l'entrée.
3. Nouvelle fonctionnalité : la fiche `actuel/` correspondante ; `choix/` seulement pour vérifier qu'une idée n'a pas déjà été refusée (section « À ne pas reproposer »).
4. Contrats détaillés (routes, champs, erreurs) : `docs/` à la demande.

## Ne pas faire
- Ne pas charger tout `choix/` ni tout `docs/`. Ne pas ouvrir `old/`.
- Ne pas reproposer une idée marquée refusée sans dire qu'elle l'a été et pourquoi.
- Les notes sont du contexte daté : revérifier dans le code avant une action importante.

Entretien et rangement du soir : `RANGER.md`.
