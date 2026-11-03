# Rangement mémoire — 2026-11-03

## Fichiers modifiés
- `actuel/INDEX.md` : état Git V2, reprise partielle, exclusions `-Pguide`, éléments non repris et débats d'architecture.
- `preferences.md` : tests quand utiles, pas systématiques ; pas de commit/push sans demande.
- `temporaire/notes/outils.md` : bilans copieur/guide datés et nuancés, lien vers l'état actuel.
- `choix/images.md` : source des choix IMG-20/21 reliée au commit socle `63c1d89`.
- `choix/outillage.md` et `choix/INDEX.md` : OUT-25, OUT-16 conservé comme historique remplacé par OUT-26.
- `temporaire/jour/2026-11-03-rangement.md` : présent rapport.

## État et suites
- Commit `63c1d89` : socle avant services/controllers/auth. Reprise actuelle : 57 fichiers modifiés, non commitée et non validée.
- Bilan rapporté dans la discussion : 255 tests, 8 échecs, 68 erreurs ; diagnostic interrompu. Ne pas l'utiliser comme bilan final.
- Le profil `-Pguide` exclut encore huit tests alors que le retrait était temporaire. À restaurer ou expliquer.
- `RecettePublication`, `RecetteContenuUpdater`, `ImgServiceImpl` et `ImgController` restent vides ; gel/contenu imbriqué, règles image et rapport HTML du portage à reprendre. La cohérence du propriétaire de l'image dans `ImgModificationDto` reste à arbitrer.
- Choix métier retenus aujourd'hui : enum Categorie simple, 8 codes, affichage géré par le front ; IMG-20/21 font partie du commit socle. Rangement des couches regroupé en OUT-25 ; OUT-26 remplace l'ancienne préférence de demande systématique avant les tests.
- Réflexion métier image à reprendre. Pas de décision sur interfaces de service ou renommage de `associations/`.

## Contrôles
- Discussions du 03/11 lues ; `git log --since='2026-11-03 00:00' --stat` et `git status` consultés.
- Avant rangement : aucun changement dans `memoire/`. Après rangement, seuls les fichiers ci-dessus sont modifiés/créés ; aucun test lancé.
