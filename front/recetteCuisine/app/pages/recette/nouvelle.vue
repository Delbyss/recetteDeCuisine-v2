<script setup lang="ts">
definePageMeta({ breadcrumb: 'Nouvelle recette', middleware: 'connecte' })
</script>

<template>
  <section>
    <header class="mb-10 max-w-3xl">
      <UBadge
        label="Nouvelle recette"
        icon="i-lucide-sparkles"
        variant="subtle"
        class="mb-4 rounded-full uppercase"
      />
      <h1 class="text-4xl sm:text-6xl">
        Partagez une recette <em class="text-primary">qui donne faim</em>.
      </h1>
      <p class="text-lg text-muted">
        Remplissez les blocs à votre rythme, la carte se met à jour en direct.
        Les champs marqués d'un <span class="text-error">*</span> sont essentiels, le reste est facultatif.
      </p>
    </header>

    <SectionRecetteEditeur />
  </section>
</template>
