<script setup lang="ts">
// Étapes de préparation : grand numéro, « Étape 2 sur 7 », puis le texte (retours à la ligne gardés).
defineProps<{ etapes: string[] }>()
</script>

<template>
  <section>
    <h2 class="mb-6 text-2xl font-bold text-highlighted">
      Préparation
    </h2>
    <p
      v-if="!etapes.length"
      class="text-muted"
    >
      Aucune étape renseignée.
    </p>
    <ol class="flex flex-col">
      <li
        v-for="(etape, i) in etapes"
        :key="i"
        class="grid grid-cols-[3.5rem_1fr] gap-2 border-b border-default py-6 first:pt-0 last:border-b-0"
      >
        <span class="text-5xl leading-none font-bold text-primary">{{ i + 1 }}</span>
        <div>
          <p class="mb-2 text-xs font-medium tracking-wide text-muted uppercase">
            Étape {{ i + 1 }} sur {{ etapes.length }}
          </p>
          <p class="leading-relaxed whitespace-pre-line">
            {{ etape }}
          </p>
        </div>
      </li>
    </ol>
  </section>
</template>
