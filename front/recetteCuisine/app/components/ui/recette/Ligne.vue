<script setup lang="ts">
import type { RecetteResume } from '~/client-api/recette'
import { images } from '~/client-api/image'

// Une recette sur une ligne (liste de mes recettes) : miniature, titre (lien vers sa page), état, catégorie,
// date et note ; « Figée » si elle a reçu des avis (son contenu ne peut plus changer). Boutons : slot actions.
defineProps<{ recette: RecetteResume }>()
</script>

<template>
  <article class="flex flex-col gap-4 rounded-2xl border border-default bg-elevated p-4 sm:flex-row sm:items-center">
    <img
      :src="images.urlRecette(recette.imgFichier)"
      :alt="recette.titre"
      class="aspect-video w-full shrink-0 rounded-xl object-cover sm:w-40"
    >

    <div class="min-w-0 flex-1">
      <NuxtLink
        :to="`/recette/${recette.id}`"
        class="text-lg font-semibold text-highlighted hover:text-primary"
      >
        {{ recette.titre }}
      </NuxtLink>
      <div class="mt-2 flex flex-wrap items-center gap-2 text-sm text-muted">
        <UBadge
          :label="recette.etat === 'PUBLIC' ? 'Publique' : 'Privée'"
          :icon="recette.etat === 'PUBLIC' ? 'i-lucide-globe' : 'i-lucide-lock'"
          :color="recette.etat === 'PUBLIC' ? 'secondary' : 'neutral'"
          variant="subtle"
        />
        <UBadge
          :label="LIBELLES_CATEGORIE[recette.categorie]"
          :icon="ICONES_CATEGORIE[recette.categorie]"
          color="neutral"
          variant="outline"
        />
        <UBadge
          v-if="recette.nombreAvis"
          label="Figée"
          icon="i-lucide-snowflake"
          color="neutral"
          variant="outline"
          title="Elle a reçu des avis : seul son état peut encore changer."
        />
        <span v-if="recette.datePublication">Publiée le {{ formaterDate(recette.datePublication) }}</span>
        <span
          v-if="recette.nombreAvis"
          class="flex items-center gap-1"
        >
          <UIcon name="i-lucide-star" />
          {{ recette.noteMoyenne?.toLocaleString('fr-FR') }} ({{ recette.nombreAvis }} avis)
        </span>
      </div>
    </div>

    <div class="flex shrink-0 flex-wrap gap-2">
      <slot name="actions" />
    </div>
  </article>
</template>
