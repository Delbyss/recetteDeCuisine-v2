<script setup lang="ts">
// Ingrédients à cocher au fil de la recette (les coches restent dans la page, rien n'est enregistré).
const props = defineProps<{
  ingredients: string[]
  portions?: number
}>()

const coches = ref<number[]>([])
watch(() => props.ingredients.join('\n'), () => {
  coches.value = []
})

function basculer(i: number) {
  coches.value = coches.value.includes(i) ? coches.value.filter(c => c !== i) : [...coches.value, i]
}
</script>

<template>
  <section class="rounded-2xl border border-default bg-default p-6">
    <div class="mb-4 flex items-baseline justify-between gap-2">
      <h2 class="text-2xl font-bold text-highlighted">
        Ingrédients
      </h2>
      <span class="text-sm text-muted">{{ ingredients.length }} ingrédient{{ ingredients.length > 1 ? 's' : '' }}</span>
    </div>

    <p
      v-if="portions"
      class="mb-4 flex items-center gap-2 rounded-lg bg-elevated px-4 py-2.5 text-sm"
    >
      <UIcon
        name="i-lucide-users"
        class="text-muted"
      />
      Pour <strong>{{ portions }} {{ portions > 1 ? 'personnes' : 'personne' }}</strong>
    </p>

    <p
      v-if="!ingredients.length"
      class="text-muted"
    >
      Aucun ingrédient renseigné.
    </p>
    <ul class="flex flex-col divide-y divide-default">
      <li
        v-for="(ingredient, i) in ingredients"
        :key="i"
        class="py-2.5"
      >
        <UCheckbox
          :model-value="coches.includes(i)"
          :label="ingredient"
          :ui="{ label: coches.includes(i) ? 'line-through text-muted' : '' }"
          @update:model-value="basculer(i)"
        />
      </li>
    </ul>
    <p
      v-if="ingredients.length"
      class="mt-3 text-xs text-muted"
    >
      Cochez les ingrédients au fur et à mesure.
    </p>
  </section>
</template>
