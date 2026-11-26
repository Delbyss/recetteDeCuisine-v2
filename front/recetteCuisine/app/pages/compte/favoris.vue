<script setup lang="ts">
definePageMeta({ breadcrumb: 'Mes favoris', middleware: 'connecte' })
</script>

<template>
  <section>
    <h1>Mes favoris</h1>
    <SectionRecetteListe
      :filtres="{ favori: true }"
      message-vide="Aucun favori pour l'instant : clique sur le cœur d'une recette pour la retrouver ici."
    />
  </section>
</template>
