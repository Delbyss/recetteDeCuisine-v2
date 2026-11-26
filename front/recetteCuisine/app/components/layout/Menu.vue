<script setup lang="ts">
const routeActuelle = useRoute()
</script>

<template>
  <header class=" border-b border-default">
    <div class="section-center py-8 flex items-center justify-between gap-4">
      <NuxtLink to="/">
        <UiLogo class="w-auto h-8 shrink-0" />
      </NuxtLink>

      <!-- Recherche et filtres seulement sur l'accueil : c'est sa liste qui les lit dans l'URL -->
      <div
        v-if="routeActuelle.path === '/'"
        class="flex flex-1 max-w-lg items-center gap-2"
      >
        <WidgetRechercheBarre
          parametre="recherche"
          placeholder="Rechercher une recette, un auteur, un #tag…"
        />
        <WidgetRechercheFiltres />
      </div>

      <div class="flex items-center gap-2">
        <!-- Temporaire : bascule clair / sombre pour tester le thème -->
        <UColorModeButton />
        <LayoutMenuCompte />
      </div>
    </div>
  </header>
</template>
