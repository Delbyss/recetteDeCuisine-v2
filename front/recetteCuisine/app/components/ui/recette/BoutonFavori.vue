<script setup lang="ts">
// Cœur des favoris, affichage seulement : rouge et plein si favori, gris en contour sinon.
// Le clic est géré par le parent (@click passe directement au bouton).
// Lucide n'a pas de cœur plein : on remplit le tracé, qui porte lui-même fill="none" (d'où [&_path]).
defineProps<{ favori: boolean }>()
</script>

<template>
  <UButton
    color="neutral"
    variant="ghost"
    :class="favori ? 'text-red-500' : 'text-dimmed'"
    :aria-label="favori ? 'Retirer de mes favoris' : 'Ajouter à mes favoris'"
    :aria-pressed="favori"
  >
    <UIcon
      name="i-lucide-heart"
      mode="svg"
      :class="['size-5', favori && '[&_path]:fill-current']"
    />
  </UButton>
</template>
