<script setup lang="ts">
// Encadré « Le conseil du chef », en fin de recette.
defineProps<{ texte: string }>()
</script>

<template>
  <aside class="rounded-2xl border border-amber-200 bg-linear-to-br from-amber-50 to-orange-50 p-6 dark:border-amber-900 dark:from-amber-950/40 dark:to-orange-950/30">
    <p class="mb-3 flex items-center gap-3 text-lg font-bold text-amber-900 dark:text-amber-200">
      <span class="flex size-9 items-center justify-center rounded-full bg-amber-400 text-white">
        <UIcon
          name="i-lucide-lightbulb"
          class="size-5"
        />
      </span>
      Le conseil du chef
    </p>
    <p class="leading-relaxed whitespace-pre-line">
      {{ texte }}
    </p>
  </aside>
</template>
