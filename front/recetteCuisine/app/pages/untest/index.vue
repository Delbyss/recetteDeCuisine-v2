<script setup lang="ts">
import { recetteGetById } from '~/client'

// useFetch (via Hey API) : data, pending et error sont réactifs.
const { data: recette, pending, error } = await recetteGetById({
  composable: 'useFetch',
  path: { id: 2 }
})
</script>

<template>
  <div>
    <h1>Test : recette 1</h1>

    <p v-if="pending">
      Chargement…
    </p>

    <p v-else-if="error">
      Erreur : {{ error.message }}
    </p>

    <div v-else-if="recette">
      <h2>{{ recette.titre }}</h2>
      <p>{{ recette.description }}</p>
      <p>Par {{ recette.auteurPseudo }} · {{ recette.portions }} portions</p>

      <h3>Ingrédients</h3>
      <ul>
        <li
          v-for="ingredient in recette.ingredients"
          :key="ingredient.id"
        >
          {{ ingredient.texte }}
        </li>
      </ul>
    </div>
  </div>
</template>
