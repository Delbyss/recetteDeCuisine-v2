<script setup lang="ts">
import { recettes } from '~/client-api/recette'
import { monCompte } from '~/client-api/personne/monCompte'

definePageMeta({ breadcrumb: 'Modifier', middleware: 'connecte' })

// Modification d'une de mes recettes : l'éditeur de création, rempli avec la recette.
// Recette introuvable ou d'un autre : rien à modifier (le back refuserait de toute façon, 403).
const route = useRoute()
const { data: recette, error } = await recettes.get(Number(route.params.id))
const compte = monCompte.lire()
const aMoi = computed(() => recette.value && recette.value.auteurId === compte.value?.id)
nommerDansFilAriane(() => `/recette/${route.params.id}`, () => recette.value?.titre)
</script>

<template>
  <section v-if="error || !recette || !aMoi">
    <h1>Modification impossible</h1>
    <p>Cette recette n'existe pas, ou ce n'est pas la vôtre.</p>
    <ULink
      to="/compte/recettes"
      class="text-primary"
    >
      Retour à mes recettes
    </ULink>
  </section>

  <section v-else>
    <header class="mb-10 max-w-3xl">
      <UBadge
        label="Modification"
        icon="i-lucide-pencil"
        variant="subtle"
        class="mb-4 rounded-full uppercase"
      />
      <h1 class="text-4xl sm:text-5xl">
        {{ recette.titre }}
      </h1>
    </header>

    <SectionRecetteEditeur :recette="recette" />
  </section>
</template>
