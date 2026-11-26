<script setup lang="ts">
// Choix de pastilles (ustensiles, tags) : champ où l'on tape (Entrée pour valider, croix pour retirer),
// et en dessous des suggestions à ajouter ou retirer d'un clic. Pas de doublon (casse ignorée).
const props = defineProps<{
  placeholder: string
  suggestions: string[]
  max: number
}>()

const choisies = defineModel<string[]>({ required: true })

const estChoisie = (texte: string) => choisies.value.some(c => c.toLowerCase() === texte.toLowerCase())

function basculer(texte: string) {
  if (estChoisie(texte)) choisies.value = choisies.value.filter(c => c.toLowerCase() !== texte.toLowerCase())
  else if (choisies.value.length < props.max) choisies.value = [...choisies.value, texte]
}

// Saisie dans le champ : doublons retirés, maximum respecté
function changer(valeurs: string[]) {
  const uniques = valeurs.filter((v, i) => valeurs.findIndex(w => w.toLowerCase() === v.toLowerCase()) === i)
  choisies.value = uniques.slice(0, props.max)
}
</script>

<template>
  <div class="flex flex-col gap-4">
    <UInputTags
      :model-value="choisies"
      :placeholder="placeholder"
      class="w-full"
      @update:model-value="changer"
    />
    <div v-if="suggestions.length">
      <p class="mb-2 text-xs font-medium tracking-wide text-muted uppercase">
        Suggestions
      </p>
      <div class="flex flex-wrap gap-2">
        <UButton
          v-for="suggestion in suggestions"
          :key="suggestion"
          :label="suggestion"
          :icon="estChoisie(suggestion) ? 'i-lucide-check' : 'i-lucide-plus'"
          :color="estChoisie(suggestion) ? 'primary' : 'neutral'"
          :variant="estChoisie(suggestion) ? 'soft' : 'outline'"
          size="sm"
          class="rounded-full"
          @click="basculer(suggestion)"
        />
      </div>
    </div>
  </div>
</template>
