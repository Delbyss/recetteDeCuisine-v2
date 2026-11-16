# Préférences de l'utilisateur

Façon de travailler et goûts durables. Les règles de code par domaine sont dans `choix/`.

## Communication
- Français, réponses directes et sobres en tokens ; vérité avant tout (« je ne sais pas » plutôt qu'inventer), faits/hypothèses distingués.
- Il réfléchit à voix haute et **change souvent d'avis** en cours de débat : retenir la décision finale, garder les variantes écartées dans `choix/`.
- Cherche des solutions **efficaces et propres « comme une bibliothèque bien faite »**, souvent limitées par Java/Spring : expliquer la limite et proposer la meilleure alternative réaliste.
- Attend une vraie vision critique (comparaison avec d'autres bibliothèques, ex. Lombok `@ToString`), pas qu'on suive simplement ce qu'il dit. Aime avoir quelques propositions (≤ 5) pour un nommage.
- « Si c'est complexe on ne le fait pas » : TP, privilégier le simple.

## Travail
- JavaScript : préfère npm par habitude et ne souhaite pas installer globalement un gestionnaire de paquets. Source : 2026-11-06, préférence exprimée explicitement pour le projet front.
- Prévenir avant d'étendre le périmètre ; audit traité point par point avec accord avant correction.
- Ne pas lancer les tests automatiquement ni à chaque changement ; les lancer quand une vérification est utile (voir OUT-26). Pas de commit/push sans demande.
- Fin de journée vers 17 h ; rangement du cerveau automatique à 18 h (`RANGER.md`).
- Signaler les fichiers temporaires créés (chemin, raison), ne pas les supprimer seul.
- Obtenir un accord spécifique avant de retirer une méthode du socle commun.
- Par « code mort », l'utilisateur entend du code remplacé et désormais inutile. Du code inutilisé mais potentiellement utile n'est pas à supprimer sur ce seul motif. Source : 2026-11-09, discussion, l. 2442.

## Code (transversal)
- Architecture lisible, sans répétition, règles centralisées (une source de vérité).
- Entités = source de vérité ; contraintes copiées vers les DTO, jamais recopiées à la main.
- Messages de validation explicites ; borne partagée → `private static final` au-dessus du champ.
- Entités : `@NoArgsConstructor` + setters seulement. Routes API terminées par `/`.
- Message d'erreur public ≠ cause technique.

Limite : aucun fichier du cerveau au-delà de 2000 lignes (fichiers chargés d'office : bien plus courts).
