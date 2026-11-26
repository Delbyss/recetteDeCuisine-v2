<script setup lang="ts">
import { h } from 'vue'

// Étoiles d'une note (1 à 5) : pleines jusqu'à la note, vides au-delà. readonly : simple affichage.
// Lucide n'a pas d'étoile pleine : l'étoile pleine est dessinée en svg (mode svg) et son tracé rempli, comme le cœur ;
// les vides gardent l'étoile en contour (sans empty-icon, le composant reprendrait l'étoile pleine).
const note = defineModel<number>({ default: 0 })
defineProps<{
  readonly?: boolean
  size?: 'xs' | 'sm' | 'md' | 'lg' | 'xl'
}>()

const EtoilePleine = () => h(resolveComponent('UIcon'), { name: 'i-lucide-star', mode: 'svg', class: '[&_path]:fill-current' })
</script>

<template>
  <UInputRating
    v-model="note"
    :readonly="readonly"
    :size="size"
    :icon="EtoilePleine"
    empty-icon="i-lucide-star"
  />
</template>
