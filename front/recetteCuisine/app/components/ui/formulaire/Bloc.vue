<script setup lang="ts">
// Un bloc numéroté du formulaire de recette : icône, numéro, titre, importance (essentiel, conseillé, facultatif),
// courte explication, et à droite un compteur facultatif (« 7 étapes »). Le contenu vient du slot.
// Fond de carte (bg-elevated) : presque blanc en clair, gris foncé en sombre, pour se détacher du fond de page.
const props = defineProps<{
  numero: number
  titre: string
  icon: string
  importance: 'essentiel' | 'conseille' | 'facultatif'
  description?: string
  compteur?: string
}>()

const BADGES = {
  essentiel: { label: 'Essentiel', color: 'primary' },
  conseille: { label: 'Conseillé', color: 'secondary' },
  facultatif: { label: 'Facultatif', color: 'neutral' }
} as const
const badge = computed(() => BADGES[props.importance])
</script>

<template>
  <section class="rounded-2xl border border-default bg-elevated p-6 shadow-sm sm:p-8">
    <header class="mb-6 flex items-start gap-4">
      <div class="relative flex size-12 shrink-0 items-center justify-center rounded-xl bg-primary/10 text-primary">
        <UIcon
          :name="icon"
          class="size-6"
        />
        <span class="absolute -top-1.5 -right-1.5 flex size-5 items-center justify-center rounded-full border border-default bg-elevated text-[10px] text-muted">
          {{ numero }}
        </span>
      </div>
      <div class="min-w-0 flex-1">
        <div class="flex flex-wrap items-center gap-2">
          <h2 class="text-2xl font-bold text-highlighted">
            {{ titre }}
          </h2>
          <UBadge
            :label="badge.label"
            :color="badge.color"
            variant="subtle"
            size="sm"
            class="uppercase"
          />
        </div>
        <p
          v-if="description"
          class="mt-1 text-sm text-muted"
        >
          {{ description }}
        </p>
      </div>
      <UBadge
        v-if="compteur"
        :label="compteur"
        color="neutral"
        variant="outline"
        class="shrink-0 rounded-full"
      />
    </header>
    <slot />
  </section>
</template>
