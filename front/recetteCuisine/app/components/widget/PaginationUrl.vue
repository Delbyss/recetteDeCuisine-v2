<script setup lang="ts">
// Pagination écrite dans l'URL (?page=2, à partir de 1) : la liste qui lit ce paramètre se recharge seule.
// Cachée s'il n'y a qu'une page.
const props = withDefaults(defineProps<{
  total: number
  parPage: number
  parametre?: string
}>(), { parametre: 'page' })

const parametres = useParametresUrl()
const ecrireUrl = useEcrireUrl(props.parametre)

// Page affichée : lue dans l'URL, un clic l'y écrit (page 1 = paramètre retiré). Autres paramètres gardés ;
// chaque page entre dans l'historique (le retour arrière revient à la page d'avant).
const page = computed({
  get: () => lirePage(parametres.value, props.parametre),
  set: (nouvelle: number) => {
    ecrireUrl({ [props.parametre]: nouvelle > 1 ? String(nouvelle) : undefined }, { historique: true })
  }
})
</script>

<template>
  <UPagination
    v-if="total > parPage"
    v-model:page="page"
    :total="total"
    :items-per-page="parPage"
    :sibling-count="1"
    show-edges
    :show-controls="false"
    variant="ghost"
    :ui="{
      list: 'bg-elevated rounded-md shadow-xl ring ring-accented p-1.5',
      prev: 'rounded-full',
      item: 'rounded-full',
      next: 'rounded-full'
    }"
    class="flex justify-center mt-8"
  >
    <!-- Seulement Avant / Après : la première et la dernière page sont toujours affichées (show-edges) -->
    <template #prev>
      <UButton
        label="Avant"
        icon="i-lucide-chevron-left"
        color="neutral"
        variant="ghost"
      />
    </template>
    <template #next>
      <UButton
        label="Après"
        trailing-icon="i-lucide-chevron-right"
        color="neutral"
        variant="ghost"
      />
    </template>
  </UPagination>
</template>
