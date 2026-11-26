<script setup lang="ts">
// Tuiles des temps (préparation, cuisson, repos) et du temps total, mis en avant. Une durée absente n'a pas de tuile.
const props = defineProps<{
  preparation?: number
  cuisson?: number
  repos?: number
}>()

const tuiles = computed(() => [
  { label: 'Préparation', icon: 'i-lucide-chef-hat', minutes: props.preparation },
  { label: 'Cuisson', icon: 'i-lucide-flame', minutes: props.cuisson },
  { label: 'Repos', icon: 'i-lucide-hourglass', minutes: props.repos }
].filter(tuile => tuile.minutes))

const total = computed(() => (props.preparation ?? 0) + (props.cuisson ?? 0) + (props.repos ?? 0))
</script>

<template>
  <div
    v-if="total"
    class="flex flex-wrap gap-3"
  >
    <div
      v-for="tuile in tuiles"
      :key="tuile.label"
      class="min-w-36 flex-1 rounded-xl border border-default bg-default p-4"
    >
      <p class="flex items-center gap-1.5 text-xs font-medium tracking-wide text-muted uppercase">
        <UIcon :name="tuile.icon" />
        {{ tuile.label }}
      </p>
      <p class="mt-1 text-2xl font-bold text-highlighted">
        {{ formaterDuree(tuile.minutes) }}
      </p>
    </div>
    <div class="min-w-36 flex-1 rounded-xl bg-olive-900 p-4 text-white">
      <p class="flex items-center gap-1.5 text-xs font-medium tracking-wide text-white/70 uppercase">
        <UIcon name="i-lucide-clock" />
        Temps total
      </p>
      <p class="mt-1 text-2xl font-bold">
        {{ formaterDuree(total) }}
      </p>
    </div>
  </div>
</template>
