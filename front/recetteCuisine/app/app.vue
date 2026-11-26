<script setup>
import { fr } from '@nuxt/ui/locale'

useHead({
  title: 'Mijote',
  htmlAttrs: {
    lang: 'fr'
  }
})
</script>

<template>
  <!-- UApp : obligatoire pour Nuxt UI (notifications, infobulles, fenêtres).
       locale fr : textes et dates des composants Nuxt UI en français (« 24 juin 2026 », « Fermer »…) -->
  <UApp :locale="fr">
    <LayoutMenu class="sticky top-0 z-100 bg-default" />
    <LayoutFilAriane />
    <!-- Contenu des pages (section-center : assets/css/main.css) -->
    <main class="section-center py-8">
      <NuxtPage />
    </main>
    <!-- Popup « Connexion requise » : une seule pour tout le site, ouverte par demanderConnexion() -->
    <WidgetCompteModaleConnexionRequise />
  </UApp>
</template>
