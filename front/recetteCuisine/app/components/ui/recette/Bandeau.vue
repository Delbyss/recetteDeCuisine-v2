<script setup lang="ts">
// Haut de la page d'une recette : la photo en grand, et dessus la catégorie, le titre, l'auteur, la date et la note.
// Slot actions : boutons posés en haut à droite de la photo (cœur des favoris).
const props = defineProps<{ recette: RecetteAffichee }>()

const date = computed(() => formaterDate(props.recette.datePublication, 'long'))
</script>

<template>
  <header class="relative overflow-hidden rounded-2xl">
    <img
      :src="recette.image"
      :alt="recette.titre"
      class="h-72 w-full object-cover sm:h-112"
    >
    <!-- Dégradé sombre en bas : le texte blanc reste lisible quelle que soit la photo -->
    <div class="absolute inset-0 bg-linear-to-t from-black/80 via-black/30 to-transparent" />

    <div class="absolute top-4 right-4 flex gap-2">
      <slot name="actions" />
    </div>

    <div class="absolute inset-x-0 bottom-0 flex flex-col gap-3 p-6 sm:p-10">
      <div class="flex flex-wrap gap-2">
        <UBadge
          v-if="recette.categorie"
          :label="LIBELLES_CATEGORIE[recette.categorie]"
          :icon="ICONES_CATEGORIE[recette.categorie]"
          color="neutral"
          variant="solid"
          class="rounded-full bg-white/90 text-black"
        />
        <UBadge
          v-if="recette.prive"
          label="Privée"
          icon="i-lucide-lock"
          color="neutral"
          variant="solid"
          class="rounded-full bg-black/60 text-white"
        />
      </div>

      <h1 class="mb-0 max-w-4xl text-3xl text-balance text-white sm:text-5xl">
        {{ recette.titre }}
      </h1>

      <div class="flex flex-wrap items-center gap-x-5 gap-y-2 text-sm text-white/90">
        <UUser
          v-if="recette.auteur"
          :name="recette.auteur.pseudo"
          :avatar="{ src: recette.auteur.image, alt: recette.auteur.pseudo }"
          size="sm"
          :ui="{ name: 'text-sm text-white' }"
        />
        <span
          v-if="date"
          class="flex items-center gap-1.5"
        >
          <UIcon name="i-lucide-calendar" />
          Publiée le {{ date }}
        </span>
        <span
          v-if="recette.note"
          class="flex items-center gap-1.5"
        >
          <UIcon name="i-lucide-star" />
          {{ recette.note.moyenne.toLocaleString('fr-FR') }} ({{ recette.note.nombreAvis }} avis)
        </span>
        <span
          v-if="recette.nombreVues"
          class="flex items-center gap-1.5"
        >
          <UIcon name="i-lucide-eye" />
          {{ recette.nombreVues }} vues
        </span>
      </div>
    </div>
  </header>
</template>
