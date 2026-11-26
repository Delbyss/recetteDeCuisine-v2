<script setup lang="ts">
import type { Avis } from '~/client-api/avis'
import { images } from '~/client-api/image'

// Un avis : l'auteur (image, pseudo), ses étoiles, la date, puis son texte s'il en a écrit un.
defineProps<{ avis: Avis }>()
</script>

<template>
  <article class="flex gap-4">
    <UAvatar
      :src="images.urlProfil(avis.auteurImgFichier)"
      :alt="avis.auteurPseudo ?? undefined"
      size="md"
    />
    <div class="min-w-0 flex-1">
      <div class="flex flex-wrap items-center gap-x-3 gap-y-1">
        <span class="font-semibold text-highlighted">{{ avis.auteurPseudo }}</span>
        <UiAvisEtoiles
          :model-value="avis.etoiles"
          readonly
          size="xs"
        />
        <time
          v-if="avis.dateAvis"
          :datetime="avis.dateAvis"
          class="text-sm text-muted"
        >{{ formaterDate(avis.dateAvis) }}</time>
      </div>
      <p
        v-if="avis.texte"
        class="mt-1.5 leading-relaxed whitespace-pre-line"
      >
        {{ avis.texte }}
      </p>
    </div>
  </article>
</template>
