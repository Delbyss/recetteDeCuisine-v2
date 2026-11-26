<script setup lang="ts">
import type { DropdownMenuItem } from '@nuxt/ui'

// Bouton « Filtres » à côté de la recherche : un menu avec les filtres ; survoler l'un d'eux ouvre ses choix
// sur le côté, un clic pose le choix (ou le retire s'il était déjà coché). Tout est dans l'URL, comme la recherche.
const parametres = useParametresUrl()
const ecrireUrl = useEcrireUrl()

const filtres = computed(() => filtresRecette())
const actifs = computed(() => filtres.value.filter(filtre => filtreActif(parametres.value, filtre)))

// Ce qui est en place ressort en couleur primaire (texte et icône)
const couleurActif = (actif: boolean) => actif ? 'primary' as const : undefined

// Case à cocher d'un choix : cochée = en place ; un seul choix par filtre, donc pas de doublon
function caseChoix(filtre: FiltreRecette, choix: ChoixFiltre): DropdownMenuItem {
  const coche = estChoisi(parametres.value, filtre, choix)
  return {
    label: choix.label,
    type: 'checkbox',
    checked: coche,
    color: couleurActif(coche),
    onUpdateChecked: cocher => ecrireUrl(changementsFiltre(filtre, cocher ? choix : undefined))
  }
}

// Un filtre : ses choix en sous-menu, sa valeur actuelle en dessous de son nom. Un seul choix : la case directement.
function entreeFiltre(filtre: FiltreRecette): DropdownMenuItem {
  const cases = filtre.choix.map(choix => caseChoix(filtre, choix))
  if (cases.length === 1) return { ...cases[0], icon: filtre.icon }
  const actif = filtreActif(parametres.value, filtre)
  const retirer = { label: 'Retirer', icon: 'i-lucide-x', onSelect: () => ecrireUrl(changementsFiltre(filtre)) }
  return {
    label: filtre.label,
    icon: filtre.icon,
    color: couleurActif(actif),
    description: actif ? valeurFiltre(parametres.value, filtre) : undefined,
    children: actif ? [cases, [retirer]] : [cases]
  }
}

function toutRetirer() {
  ecrireUrl(Object.assign({}, ...actifs.value.map(filtre => changementsFiltre(filtre))))
}

const items = computed(() => {
  const entrees = filtres.value.map(entreeFiltre)
  return actifs.value.length
    ? [entrees, [{ label: 'Retirer tous les filtres', icon: 'i-lucide-x', onSelect: toutRetirer }]]
    : [entrees]
})
</script>

<template>
  <UDropdownMenu
    :items="items"
    :content="{ align: 'end' }"
    :ui="{ content: 'w-60' }"
  >
    <UButton
      icon="i-lucide-sliders-horizontal"
      label="Filtres"
      color="neutral"
      variant="outline"
    >
      <template
        v-if="actifs.length"
        #trailing
      >
        <UBadge
          :label="actifs.length"
          size="sm"
        />
      </template>
    </UButton>
  </UDropdownMenu>
</template>
