<script setup lang="ts">
import { monCompte } from '~/client-api/personne/monCompte'
import { images } from '~/client-api/image'

definePageMeta({ breadcrumb: 'Mon compte', middleware: 'connecte' })

// Mon compte : image, pseudo, mail, modification du profil et déconnexion. Pas connecté : renvoyé à la connexion (middleware).
const compte = monCompte.lire()

const image = computed(() =>
  images.urlProfil(compte.value?.imgFichier)
)

// Vrai : le formulaire de modification remplace l'affichage du profil.
const enModification = ref(false)
</script>

<template>
  <section>
    <h1>Mon compte</h1>

    <!-- Carte Nuxt UI : coins arrondis, fond sable (bg-accented) ; ui.body garde mes marges intérieures -->
    <UCard
      variant="soft"
      class="mt-10 w-fit bg-accented"
      :ui="{ body: 'px-10 pt-8 pb-12' }"
    >
      <!-- Formulaire de modification du profil -->
      <SectionCompteFormulaireProfil
        v-if="compte && enModification"
        :compte="compte"
        @fin="enModification = false"
      />

      <!-- Info profil quand connecter -->
      <div
        v-else-if="compte"
        class="flex flex-col items-start gap-4"
      >
        <UAvatar
          :src="image"
          :alt="compte.pseudo"
          size="3xl"
        />
        <p><strong>Pseudo :</strong> {{ compte.pseudo }}</p>
        <p><strong>Adresse mail :</strong> {{ compte.adresseMail }}</p>

        <UButton
          label="Modifier mon profil"
          icon="i-lucide-user-pen"
          color="neutral"
          variant="outline"
          @click="enModification = true"
        />
        <UiCompteBoutonDeconnexion />
      </div>
    </UCard>
  </section>
</template>
