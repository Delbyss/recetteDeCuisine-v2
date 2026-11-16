# Front Nuxt — état au 2026-11-09

Le socle Nuxt 4 / Nuxt UI / Tailwind est installé sous `front/recetteCuisine/`. Le thème, le logo et un menu minimal sont en place; `app.vue` garde `UApp`, le menu et `NuxtPage`. Le bouton de thème est temporaire. Hey API a été testé hors du front, mais aucun client ni Zod n'y est installé. Le front reste non suivi par Git.

## Tâches ouvertes
- Décider si `app.config.ts` doit aligner primary/secondary/neutral sur terracotta/olive/taupe ; actuellement green/slate.
- Intégrer le client généré depuis OpenAPI et choisir Hey API/Zod ou une autre combinaison; tester dans le front les opérations et erreurs décrites.
- Intégrer le front au backend et configurer/revalider le proxy de développement retenu dans OUT-29 avec Nuxt.
- Examiner les 27 vulnérabilités rapportées par `npm install` et les scripts d’installation signalés comme bloqués (`esbuild` ×2, `vue-demi`) ; aucune analyse détaillée n’est consignée.
- Vérifier la cause de l’écart entre la pipette (`#1E1614`) et la couleur CSS sombre (`#1A1512`) ; cause inconnue.
- Demander confirmation avant de nettoyer les temporaires rapportés dans la discussion ; leur existence n’a pas été revérifiée. Chemins dans [outils](../temporaire/notes/outils.md).

La demande de supprimer le contenu de template de `app.vue` est faite. `app/pages/index.vue` est quasi vide; l'interface recette reste à construire.
