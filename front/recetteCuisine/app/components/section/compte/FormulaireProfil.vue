<script setup lang="ts">
import type { FormSubmitEvent } from '@nuxt/ui'
import type { components } from '~/client-api/types/api'
import { monCompte } from '~/client-api/personne/monCompte'
import { images } from '~/client-api/image'

type Compte = components['schemas']['PersonneCompteDto']
type Saisie = { pseudo: string, imgId?: number }

// Formulaire de modification de mon profil (PUT) : pseudo et image ; le mail est affiché,
// pas modifiable (le back refuse de le changer : 501).
const props = defineProps<{ compte: Compte }>()

// Erreur renvoyée par le back (pseudo déjà pris : 409, image refusée : 400…), affichée au-dessus des boutons.
const erreur = ref<ErreurAffichee | null>(null)
// fin : enregistré ou annulé, la page repasse en affichage.
const emit = defineEmits<{ fin: [] }>()

const saisie = reactive<Saisie>({ pseudo: props.compte.pseudo, imgId: props.compte.imgId })

// Images au choix : les miennes et celles par défaut (galerie du back).
const { data: galerie, refresh: rechargerGalerie } = await images.getAll({ query: { size: 100 } })

// Nouvelle image envoyée depuis l'ordinateur : ajoutée à la galerie et choisie tout de suite.
const envoiEnCours = ref(false)
// Champ fichier du navigateur, caché : c'est le petit bouton « Envoyer une image » qui l'ouvre.
const champFichier = ref<HTMLInputElement | null>(null)
async function envoyerImage(evenement: Event) {
  const fichier = (evenement.target as HTMLInputElement).files?.[0]
  if (!fichier) return
  erreur.value = null
  envoiEnCours.value = true
  try {
    const image = await images.envoyer(fichier)
    await rechargerGalerie()
    saisie.imgId = image.id
  } catch (e) {
    erreur.value = erreurAffichee(e)
  } finally {
    envoiEnCours.value = false
  }
}

// Règles du pseudo, les mêmes qu'à l'inscription (utils/reglesCompte)
function valider(etat: Partial<Saisie>) {
  return erreursFormulaire({ pseudo: erreurPseudo(etat.pseudo) })
}

async function enregistrer(evenement: FormSubmitEvent<Saisie>) {
  erreur.value = null
  try {
    // PUT complet : le mail est renvoyé tel quel ; imgId absent = pas d'image.
    await monCompte.remplacer({
      pseudo: evenement.data.pseudo,
      adresseMail: props.compte.adresseMail,
      imgId: saisie.imgId
    })
    emit('fin')
  } catch (e) {
    erreur.value = erreurAffichee(e)
  }
}
</script>

<template>
  <UForm
    :state="saisie"
    :validate="valider"
    class="flex flex-col gap-4 max-w-sm"
    @submit="enregistrer"
  >
    <UFormField
      label="Pseudo"
      name="pseudo"
      required
    >
      <UInput v-model="saisie.pseudo" />
    </UFormField>

    <UFormField
      label="Image"
      description="Une de tes images, une image par défaut, ou une nouvelle depuis ton ordinateur (5 Mo max)."
    >
      <div class="flex flex-wrap items-center gap-3">
        <button
          type="button"
          title="Aucune image"
          :class="saisie.imgId ? 'opacity-50' : 'ring-2 ring-primary rounded-full'"
          @click="saisie.imgId = undefined"
        >
          <!-- Pas d'image : icône barrée (l'affichage prendra alors l'image par défaut) -->
          <UAvatar
            icon="i-lucide-image-off"
            alt="Aucune image"
            size="xl"
          />
        </button>
        <button
          v-for="image in galerie?.content ?? []"
          :key="image.id"
          type="button"
          :class="saisie.imgId === image.id ? 'ring-2 ring-primary rounded-full' : 'opacity-50'"
          @click="saisie.imgId = image.id"
        >
          <UAvatar
            :src="images.urlProfil(image.fichier)"
            :alt="`Image ${image.id}`"
            size="xl"
          />
        </button>
      </div>
      <input
        ref="champFichier"
        type="file"
        accept="image/png,image/jpeg,image/webp,image/gif"
        class="hidden"
        @change="envoyerImage"
      >
      <UButton
        label="Envoyer une image"
        icon="i-lucide-upload"
        size="xs"
        color="neutral"
        variant="outline"
        class="mt-3"
        :loading="envoiEnCours"
        @click="champFichier?.click()"
      />
    </UFormField>

    <UFormField
      label="Adresse mail"
      description="Non modifiable."
    >
      <UInput
        :model-value="compte.adresseMail"
        disabled
      />
    </UFormField>

    <UiAlerteErreur :erreur="erreur" />

    <div class="flex gap-2">
      <UButton
        type="submit"
        label="Enregistrer"
        icon="i-lucide-check"
      />
      <UButton
        label="Annuler"
        color="neutral"
        variant="outline"
        @click="emit('fin')"
      />
    </div>
  </UForm>
</template>
