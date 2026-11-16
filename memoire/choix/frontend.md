# Front Nuxt (FRONT)

Le front du TP utilise Nuxt 4 et Nuxt UI avec la palette Mijote et un logo vectoriel réutilisable.
Les choix ci-dessous décrivent le socle installé et les décisions validées au 2026-11-06.
Source des échanges : [discussion du 2026-11-06](/home/h-delaplace/.local/state/cerveau-recette/discussions/2026-11-06.md).

### FRONT-01 — Nuxt 4 avec template UI et Tailwind
- Statut : actif
- Source : 2026-11-06 (discussion, l. 240–307) ; état confirmé dans `front/recetteCuisine/package.json`, non commité
- Choix : Utiliser Nuxt 4 stable avec le template Nuxt UI (`ui`), qui inclut Tailwind, plutôt que Vue seul. Le template UI a effectivement été choisi.
- Pourquoi : L’utilisateur a précisé que le projet doit utiliser Nuxt et choisi le template UI après explication de ses composants.
- Écarté : Nuxt 5 nightly — instable et non retenu pour ce TP.
- Code : `front/recetteCuisine/package.json`

### FRONT-02 — npm sans gestionnaire global, dépôt Git à la racine
- Statut : actif
- Source : 2026-11-06 (discussion, l. 308–387) ; état confirmé dans `front/recetteCuisine/package.json`, non commité
- Choix : Utiliser npm, déjà préféré par habitude, sans installer de gestionnaire global ; conserver le dépôt Git à la racine du projet.
- Pourquoi : L’utilisateur a explicitement dit qu’il préfère npm et ne veut rien installer globalement. La migration depuis les fichiers pnpm et le retrait du `.git` imbriqué sont rapportés comme réalisés.
- Écarté : Installer pnpm globalement pour suivre le choix du template — l’utilisateur ne veut pas installer globalement.
- Code : `front/recetteCuisine/package.json`, dépôt Git à la racine

### FRONT-03 — Palette Mijote cohérente en clair et sombre
- Statut : actif
- Source : 2026-11-06 (discussion, l. 388–456) ; `front/recetteCuisine/app/assets/css/main.css`, non commité
- Choix : Conserver une palette chaude crème, cacao, terracotta, olive et taupe avec des valeurs distinctes pour les modes clair et sombre. L’utilisateur a demandé de rendre le thème sombre cohérent.
- Pourquoi : Le mode sombre par défaut de Nuxt UI donnait un rendu noir bleuté ; l’utilisateur a demandé un thème sombre assorti à sa palette.
- Écarté : Forcer le mode clair et retirer le bouton de mode — l’utilisateur a explicitement demandé un thème sombre cohérent.
- Code : `app/assets/css/main.css`, `app/app.config.ts`

### FRONT-04 — Logo en composant Vue inline, SVG conservé
- Statut : actif
- Source : 2026-11-06 (discussion, l. 457–671) ; `front/recetteCuisine/app/components/AppLogo.vue` et `app/app.vue`, non commités
- Choix : Afficher le logo par un composant Vue contenant le SVG inline. La casserole utilise `fill-primary`, le texte `currentColor` et `text-highlighted`. Garder `assets/Logo.svg` et `Logo.png` comme sources.
- Pourquoi : L’utilisateur a jugé le tracé fidèle. Après comparaison des formats, il a demandé le composant Vue pour disposer des classes de thème et retirer `v-html`.
- Écarté : Réintroduire `?raw`/`v-html` pour le logo — le composant Vue retenu rend cette injection inutile.
- Code : `app/components/AppLogo.vue`, `app/app.vue`, `app/assets/Logo.svg`, `app/assets/Logo.png`

### FRONT-05 — Menu propre au projet dans la racine de l'application
- Statut : actif
- Source : 2026-11-09 (session Claude Code, demande de l'utilisateur) ; non commité
- Choix : `app.vue` conserve `UApp`, le menu du projet et `NuxtPage`; titre `Mijote`, langue `fr`. Le menu affiche le logo. Le bouton de thème est temporaire, pour vérifier les couleurs.
- Pourquoi : Retirer les éléments du template et garder le menu de l'utilisateur; le bouton a été demandé pour tester le thème.
- Code : `app/app.vue`, `app/components/TemplateMenu.vue`.
