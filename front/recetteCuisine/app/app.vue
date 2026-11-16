<script setup>
useHead({
  title: 'Mijote',
  htmlAttrs: {
    lang: 'fr'
  }
})
</script>

<template>
  <!-- UApp : obligatoire pour Nuxt UI (notifications, infobulles, fenêtres) -->
  <UApp>
    <TemplateMenu />

    <NuxtPage />
  </UApp>
</template>
