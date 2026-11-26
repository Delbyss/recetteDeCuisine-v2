<script setup lang="ts">
// Une recette affichée en entier : page de la recette et aperçu du formulaire de création (même rendu).
// Sur grand écran : ingrédients et ustensiles à gauche (restent visibles en défilant), étapes et conseil à droite.
// Cœur des favoris en haut à droite de la photo ; pas dans l'aperçu (recette sans id).
const props = defineProps<{ recette: RecetteAffichee }>()

const { favori, cliquer } = useFavori(() => props.recette.id, () => props.recette.favori)
</script>

<template>
  <article class="flex flex-col gap-8">
    <UiRecetteBandeau :recette="recette">
      <template
        v-if="recette.id"
        #actions
      >
        <UiRecetteBoutonFavori
          :favori="favori"
          size="xl"
          class="rounded-full bg-white/90 shadow-md hover:bg-white"
          @click="cliquer"
        />
      </template>
    </UiRecetteBandeau>

    <p
      v-if="recette.description"
      class="max-w-4xl font-serif text-xl leading-relaxed text-muted italic"
    >
      {{ recette.description }}
    </p>

    <UiRecetteTemps
      :preparation="recette.preparationMinutes"
      :cuisson="recette.cuissonMinutes"
      :repos="recette.reposMinutes"
    />

    <UiRecettePastilles
      v-if="recette.tags.length"
      :elements="recette.tags"
      prefixe="#"
    />

    <div class="grid items-start gap-8 lg:grid-cols-[minmax(0,24rem)_1fr]">
      <div class="flex flex-col gap-6 lg:sticky lg:top-32">
        <WidgetRecetteIngredients
          :ingredients="recette.ingredients"
          :portions="recette.portions"
        />
        <section
          v-if="recette.ustensiles.length"
          class="rounded-2xl border border-default bg-default p-6"
        >
          <h2 class="mb-4 text-2xl font-bold text-highlighted">
            Ustensiles
          </h2>
          <UiRecettePastilles :elements="recette.ustensiles" />
        </section>
      </div>

      <div class="flex flex-col gap-8">
        <UiRecetteEtapes :etapes="recette.etapes" />
        <UiRecetteConseil
          v-if="recette.conseils"
          :texte="recette.conseils"
        />
      </div>
    </div>
  </article>
</template>
