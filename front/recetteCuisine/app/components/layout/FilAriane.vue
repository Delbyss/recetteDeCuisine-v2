<script setup lang="ts">
import type { BreadcrumbItem } from '@nuxt/ui'
import type { RouteMeta } from 'vue-router'

// Fil d'Ariane : un niveau par morceau de l'URL actuelle, précédé de l'accueil.
// Un niveau sans page (/recette) et sans nom donné par une page est sauté : « Accueil › Tarte tatin ».
const routeActuelle = useRoute()
// Toutes les routes du site, chacune avec son chemin et sa meta
const routeAll = useRouter().getRoutes()
// Noms donnés par les pages après chargement (titre d'une recette) : composables/filAriane
const nomsDonnes = nomsFilAriane()

// Nom d'un niveau : le breadcrumb déclaré par sa page (definePageMeta), sinon le nom par défaut
function nomAffiche(meta: RouteMeta | undefined, nomParDefaut: string) {
  return typeof meta?.breadcrumb === 'string' ? meta.breadcrumb : nomParDefaut
}

const cheminActuel = computed<BreadcrumbItem[]>(() => {
  // Accueil ajouté en dur (on a forcement un accueil)
  const routeAccueil = routeAll.find(route => route.path === '/')
  const niveaux: BreadcrumbItem[] = [
    { label: nomAffiche(routeAccueil?.meta, 'Accueil'), icon: 'i-lucide-house', to: '/' }
  ]

  let cheminNiveau = ''
  for (const morceau of routeActuelle.path.split('/').filter(Boolean)) {
    cheminNiveau += '/' + morceau
    // Dernier niveau : la route actuelle (une route à paramètre n'a pas ce chemin exact dans routeAll)
    const routeNiveau = cheminNiveau === routeActuelle.path
      ? routeActuelle
      : routeAll.find(route => route.path === cheminNiveau)
    const nomDonne = nomsDonnes.value[cheminNiveau]
    if (!routeNiveau && !nomDonne) continue
    niveaux.push({ label: nomAffiche(routeNiveau?.meta, nomDonne ?? morceau), to: cheminNiveau })
  }
  return niveaux
})
</script>

<template>
  <nav class="py-5">
    <UBreadcrumb
      class="section-center"
      :items="cheminActuel"
    />
  </nav>
</template>
