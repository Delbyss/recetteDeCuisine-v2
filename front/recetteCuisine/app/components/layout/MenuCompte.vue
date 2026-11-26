<script setup lang="ts">
import type { DropdownMenuItem } from '@nuxt/ui'
import { monCompte } from '~/client-api/personne/monCompte'
import { images } from '~/client-api/image'

// Partie « compte » de l'en-tête. Connecté : mon image ronde, qui ouvre le menu de tout ce qui est à moi.
// Pas connecté : bouton « Se connecter ».
const compte = monCompte.lire()

const image = computed(() => images.urlProfil(compte.value?.imgFichier))

// En-tête (qui est connecté), mes pages, puis la déconnexion à part, en rouge
const items = computed<DropdownMenuItem[][]>(() => [
  [{ type: 'label', label: compte.value?.pseudo, description: compte.value?.adresseMail, avatar: { src: image.value } }],
  [
    { label: 'Nouvelle recette', icon: 'i-lucide-plus', to: '/recette/nouvelle' },
    { label: 'Mes recettes', icon: 'i-lucide-book-open', to: '/compte/recettes' },
    { label: 'Mes favoris', icon: 'i-lucide-heart', to: '/compte/favoris' },
    { label: 'Mon compte', icon: 'i-lucide-user', to: '/compte' }
  ],
  [{ ...DECONNEXION, onSelect: seDeconnecter }]
])
</script>

<template>
  <!-- ClientOnly : le serveur n'a jamais de jeton (il afficherait toujours « Se connecter ») ;
       on laisse le navigateur décider, une fois la session restaurée. -->
  <ClientOnly>
    <UDropdownMenu
      v-if="compte"
      :items="items"
      :content="{ align: 'end' }"
      :ui="{ content: 'w-64' }"
    >
      <UButton
        color="neutral"
        variant="ghost"
        class="rounded-full p-0.5"
        :aria-label="`Menu de ${compte.pseudo}`"
      >
        <UAvatar
          :src="image"
          :alt="compte.pseudo"
          size="md"
        />
      </UButton>
    </UDropdownMenu>
    <UiCompteBoutonConnexion v-else />
  </ClientOnly>
</template>
