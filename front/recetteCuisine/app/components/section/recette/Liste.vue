<script setup lang="ts">
import { recettes } from '~/client-api/recette'
import { monCompte } from '~/client-api/personne/monCompte'

// Liste de recettes en cartes : les filtres posés par la page (par défaut le catalogue public ; mes favoris :
// { favori: true }), plus la recherche et les filtres de l'URL (voir utils/filtresRecette), paginée par ?page=.
const props = withDefaults(defineProps<{
  filtres?: Record<string, string | boolean>
  messageVide?: string
}>(), { filtres: () => ({ etat: 'PUBLIC' }), messageVide: 'Aucune recette trouvée.' })

const PAR_PAGE = 12

const parametres = useParametresUrl()

// computed : quand l'URL change, la query change et la liste se recharge seule.
// Page : 1 dans l'URL = 0 pour le back (Spring compte à partir de 0).
const query = computed(() => ({
  ...props.filtres,
  size: PAR_PAGE,
  page: lirePage(parametres.value, 'page') - 1,
  ...queryFiltresRecette(parametres.value)
}))
const { data, refresh } = await recettes.getAll({ query })

// L'accueil est construit par le serveur, sans session : tous les cœurs y sont gris. Dans le navigateur, si
// je suis connecté (et à chaque connexion / déconnexion), la liste est rechargée avec mes favoris.
// onNuxtReady, pas onMounted : tant que Nuxt reprend la page du serveur (hydratation), un refresh renvoie
// les données du serveur sans rien redemander.
const connecte = computed(() => monCompte.estConnecte)
onNuxtReady(() => {
  if (connecte.value) refresh()
})
watch(connecte, () => refresh())
</script>

<template>
  <UBlogPosts>
    <WidgetRecetteCarte
      v-for="recette in data?.content ?? []"
      :key="recette.id"
      :recette="recette"
    />
  </UBlogPosts>

  <p
    v-if="data && data.content?.length === 0"
    class="text-muted"
  >
    {{ messageVide }}
  </p>

  <WidgetPaginationUrl
    class="sticky bottom-0 p-10"
    :total="data?.page?.totalElements ?? 0"
    :par-page="PAR_PAGE"
  />
</template>
