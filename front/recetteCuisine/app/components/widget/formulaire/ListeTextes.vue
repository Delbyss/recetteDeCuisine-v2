<script setup lang="ts">
// Liste de textes modifiable (ingrédients, étapes) : une ligne par élément, croix pour retirer, bouton pour ajouter.
// numerotee : pastille 1, 2, 3… et flèches pour changer l'ordre ; multiligne : zone de texte au lieu d'un champ.
const props = withDefaults(defineProps<{
  placeholder: string
  labelAjout: string
  max: number
  numerotee?: boolean
  multiligne?: boolean
}>(), { numerotee: false, multiligne: false })

const elements = defineModel<string[]>({ required: true })

// Chaque changement crée une nouvelle liste : le parent voit toujours une liste neuve
function modifier(i: number, texte: string) {
  elements.value = elements.value.map((ancien, j) => j === i ? texte : ancien)
}

function retirer(i: number) {
  elements.value = elements.value.filter((_, j) => j !== i)
}

function deplacer(i: number, decalage: -1 | 1) {
  const copie = [...elements.value]
  const [element] = copie.splice(i, 1)
  copie.splice(i + decalage, 0, element ?? '')
  elements.value = copie
}

function ajouter() {
  if (elements.value.length < props.max) elements.value = [...elements.value, '']
}
</script>

<template>
  <div class="flex flex-col gap-3">
    <div
      v-for="(texte, i) in elements"
      :key="i"
      class="flex items-start gap-3"
    >
      <span
        v-if="numerotee"
        class="mt-1.5 flex size-8 shrink-0 items-center justify-center rounded-full bg-primary/15 font-bold text-primary"
      >{{ i + 1 }}</span>
      <UTextarea
        v-if="multiligne"
        :model-value="texte"
        :placeholder="placeholder"
        :rows="2"
        autoresize
        class="flex-1"
        @update:model-value="modifier(i, String($event))"
      />
      <UInput
        v-else
        :model-value="texte"
        :placeholder="placeholder"
        class="flex-1"
        @update:model-value="modifier(i, String($event))"
      />
      <div class="flex shrink-0 items-center">
        <template v-if="numerotee">
          <UButton
            icon="i-lucide-arrow-up"
            color="neutral"
            variant="ghost"
            :disabled="i === 0"
            aria-label="Monter"
            @click="deplacer(i, -1)"
          />
          <UButton
            icon="i-lucide-arrow-down"
            color="neutral"
            variant="ghost"
            :disabled="i === elements.length - 1"
            aria-label="Descendre"
            @click="deplacer(i, 1)"
          />
        </template>
        <UButton
          icon="i-lucide-trash-2"
          color="neutral"
          variant="ghost"
          aria-label="Retirer"
          @click="retirer(i)"
        />
      </div>
    </div>

    <UButton
      :label="labelAjout"
      icon="i-lucide-plus"
      color="neutral"
      variant="outline"
      block
      class="border border-dashed border-accented ring-0"
      :disabled="elements.length >= max"
      @click="ajouter"
    />
  </div>
</template>
