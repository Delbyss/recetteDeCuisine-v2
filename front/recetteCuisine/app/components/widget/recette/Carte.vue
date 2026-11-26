<script setup lang="ts">
import { images } from '~/client-api/image'

// Carte d'une recette dans une liste : clic = page de la recette.
// Image par défaut (public/images/recette-defaut.svg) si la recette n'a pas d'image.
// apercu : carte d'une recette pas encore créée (formulaire) : image donnée par la page, ni lien ni cœur.
// Image recadrée au centre (object-center) : par défaut, UBlogPost recadre par le haut et coupe le bas.
// Date de publication posée en bas à gauche de l'image.
const props = defineProps<{
  recette: RecetteCarte
  image?: string
  apercu?: boolean
}>()

// Auteur avec son image (image par défaut s'il n'en a pas)
const auteurs = computed(() => props.recette.auteurPseudo
  ? [{
      name: props.recette.auteurPseudo,
      avatar: { src: images.urlProfil(props.recette.auteurImgFichier), alt: props.recette.auteurPseudo }
    }]
  : undefined)

// Tags affichés : les 3 premiers, puis « … » s'il y en a d'autres
const TAGS_MAX = 3
const tags = computed(() => (props.recette.tags ?? []).filter(tag => tag !== null))
const tagsAffiches = computed(() => tags.value.slice(0, TAGS_MAX))

// Note moyenne en français (4,5) ; sans avis : rien à moyenner
const note = computed(() => props.recette.noteMoyenne?.toLocaleString('fr-FR') ?? '–')

// Cœur des favoris (composables/favori)
const { favori, cliquer: clicFavori } = useFavori(() => props.recette.id, () => props.recette.favori)
</script>

<template>
  <UBlogPost
    :title="recette.titre"
    :description="recette.description ?? undefined"
    :authors="auteurs"
    :to="apercu ? undefined : `/recette/${recette.id}`"
    :ui="{ meta: 'flex-wrap gap-1.5' }"
  >
    <!-- Image, rendue ici pour poser la date dessus : la zone header de UBlogPost est déjà en position relative.
         Classes de l'image reprises du composant (ui.image) : même recadrage et même zoom au survol. -->
    <template #header="{ ui }">
      <img
        :src="image ?? images.urlRecette(recette.imgFichier)"
        :alt="recette.titre"
        :class="ui.image({ class: 'object-center', to: !apercu })"
      >
      <time
        v-if="recette.datePublication"
        :datetime="recette.datePublication"
        class="absolute bottom-3 left-4 flex items-center gap-1.5 rounded-full bg-black/55 px-2.5 py-1 text-xs font-medium text-white backdrop-blur-sm"
      >
        <UIcon
          name="i-lucide-calendar"
          class="size-3.5"
        />
        {{ formaterDate(recette.datePublication) }}
      </time>
    </template>

    <!-- Sous l'image : la catégorie, puis les tags -->
    <template #badge>
      <UBadge
        v-if="recette.categorie"
        :label="LIBELLES_CATEGORIE[recette.categorie]"
        :icon="ICONES_CATEGORIE[recette.categorie]"
        color="neutral"
        variant="subtle"
      />
      <UBadge
        v-for="tag in tagsAffiches"
        :key="tag"
        :label="`#${tag}`"
        color="primary"
        variant="soft"
      />
      <span
        v-if="tags.length > TAGS_MAX"
        class="text-muted"
      >…</span>
    </template>

    <!-- Note et nombre d'avis, cœur des favoris. relative : passe au-dessus du lien qui couvre toute la carte -->
    <template #footer>
      <div class="relative flex items-center justify-between px-4 pb-4 sm:px-6">
        <span class="flex items-center gap-1 text-sm text-muted">
          <UIcon
            name="i-lucide-star"
            class="size-4 text-primary"
          />
          <span class="font-medium text-default">{{ note }}</span>
          ({{ recette.nombreAvis ?? 0 }} avis)
        </span>
        <UiRecetteBoutonFavori
          v-if="!apercu"
          :favori="favori"
          @click="clicFavori"
        />
      </div>
    </template>
  </UBlogPost>
</template>
