<script setup lang="ts">
// Petites pastilles arrondies (tags, ustensiles) ; prefixe : « # » pour les tags.
withDefaults(defineProps<{
  elements: string[]
  prefixe?: string
}>(), { prefixe: '' })
</script>

<template>
  <ul class="flex flex-wrap gap-2">
    <li
      v-for="element in elements"
      :key="element"
    >
      <UBadge
        :label="`${prefixe}${element}`"
        color="neutral"
        variant="soft"
        size="lg"
        class="rounded-full"
      />
    </li>
  </ul>
</template>
