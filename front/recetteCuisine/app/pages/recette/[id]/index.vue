<script setup lang="ts">
import { recettes } from '~/client-api/recette'

// Page d'une recette : /recette/5 (l'id vient de l'adresse). La recette, puis ses avis.
// Recette inexistante, privée d'un autre, ou id invalide : le back répond en erreur → « Recette introuvable ».
const route = useRoute()
const { data: recette, error, refresh } = await recettes.get(Number(route.params.id))

const affichee = computed(() => recette.value ? depuisRecetteLue(recette.value) : undefined)
nommerDansFilAriane(() => route.path, () => recette.value?.titre)
</script>

<template>
  <section v-if="error || !recette || !affichee">
    <h1>Recette introuvable</h1>
    <p>Elle n'existe pas, ou elle est privée.</p>
    <ULink
      to="/"
      class="text-primary"
    >
      Retour à l'accueil
    </ULink>
  </section>

  <div
    v-else
    class="flex flex-col gap-16"
  >
    <SectionRecetteDetail :recette="affichee" />
    <!-- Mon avis changé : la recette est rechargée (note moyenne, nombre d'avis) -->
    <SectionRecetteAvis
      :recette-id="recette.id!"
      :auteur-id="recette.auteurId"
      :note="affichee.note"
      @change="refresh"
    />
  </div>
</template>
