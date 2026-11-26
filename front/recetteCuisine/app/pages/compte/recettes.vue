<script setup lang="ts">
definePageMeta({ breadcrumb: 'Mes recettes', middleware: 'connecte' })
</script>

<template>
  <section>
    <header class="mb-8 flex flex-wrap items-center justify-between gap-4">
      <h1 class="mb-0">
        Mes recettes
      </h1>
      <UButton
        label="Nouvelle recette"
        icon="i-lucide-plus"
        to="/recette/nouvelle"
      />
    </header>
    <SectionCompteMesRecettes />
  </section>
</template>
