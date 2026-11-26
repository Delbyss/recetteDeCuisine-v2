<script setup lang="ts">
// Choix de la catégorie : une carte par catégorie (icône + libellé), la choisie entourée et cochée.
const categorie = defineModel<Categorie>()

const CATEGORIES = Object.keys(LIBELLES_CATEGORIE) as Categorie[]
</script>

<template>
  <div class="grid grid-cols-2 gap-3 sm:grid-cols-4">
    <button
      v-for="code in CATEGORIES"
      :key="code"
      type="button"
      :aria-pressed="categorie === code"
      class="relative flex flex-col items-start gap-3 rounded-xl border p-4 text-left transition-colors"
      :class="categorie === code ? 'border-primary bg-primary/10 text-primary' : 'border-default hover:bg-encart'"
      @click="categorie = code"
    >
      <span
        class="flex size-9 items-center justify-center rounded-lg"
        :class="categorie === code ? 'bg-primary text-inverted' : 'bg-encart text-muted'"
      >
        <UIcon
          :name="ICONES_CATEGORIE[code]"
          class="size-5"
        />
      </span>
      <span class="text-sm font-medium">{{ LIBELLES_CATEGORIE[code] }}</span>
      <UIcon
        v-if="categorie === code"
        name="i-lucide-circle-check"
        class="absolute top-3 right-3 size-5"
      />
    </button>
  </div>
</template>
