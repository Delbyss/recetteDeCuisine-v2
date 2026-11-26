<script setup lang="ts">
import { avisDe } from '~/client-api/avis'

// Les avis d'une recette : la note moyenne, mon avis (à gauche) et les avis des autres (à droite, les plus
// récents d'abord, 5 de plus à chaque clic). change : mon avis a changé (la page recharge la note de la recette).
const props = defineProps<{
  recetteId: number
  auteurId: number
  note?: RecetteAffichee['note']
}>()
const emit = defineEmits<{ change: [] }>()

const PAR_LOT = 5
const nombre = ref(PAR_LOT)
const query = computed(() => ({ size: nombre.value, sort: 'dateAvis,desc' }))
const { data } = await avisDe(props.recetteId).getAll({ query }, { lazy: true })

const total = computed(() => data.value?.page?.totalElements ?? 0)
</script>

<template>
  <section
    id="avis"
    class="flex flex-col gap-6"
  >
    <header class="flex flex-wrap items-baseline gap-x-4 gap-y-1">
      <h2 class="text-2xl font-bold text-highlighted">
        Avis
      </h2>
      <p
        v-if="note"
        class="flex items-center gap-2 text-muted"
      >
        <UiAvisEtoiles
          :model-value="Math.round(note.moyenne)"
          readonly
          size="sm"
        />
        <span class="font-semibold text-highlighted">{{ note.moyenne.toLocaleString('fr-FR') }}</span>
        sur 5 · {{ note.nombreAvis }} avis
      </p>
    </header>

    <div class="grid items-start gap-8 lg:grid-cols-[minmax(0,24rem)_1fr]">
      <WidgetAvisMonAvis
        :recette-id="recetteId"
        :auteur-id="auteurId"
        @change="emit('change')"
      />

      <div>
        <p
          v-if="data && !total"
          class="text-muted"
        >
          Pas encore d'avis : soyez le premier à donner le vôtre !
        </p>
        <ul class="flex flex-col divide-y divide-default">
          <li
            v-for="avis in data?.content ?? []"
            :key="avis.personneId"
            class="py-5 first:pt-0"
          >
            <UiAvisCarte :avis="avis" />
          </li>
        </ul>
        <UButton
          v-if="total > nombre"
          :label="`Voir plus d'avis (${total - nombre})`"
          color="neutral"
          variant="outline"
          class="mt-4"
          @click="nombre += PAR_LOT"
        />
      </div>
    </div>
  </section>
</template>
