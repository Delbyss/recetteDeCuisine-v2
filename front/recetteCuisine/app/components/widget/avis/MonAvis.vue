<script setup lang="ts">
import { avisDe, type Avis } from '~/client-api/avis'
import { monCompte } from '~/client-api/personne/monCompte'

// Mon avis sur la recette : le donner (étoiles + texte facultatif), puis le modifier ou le supprimer.
// Pas connecté : bouton qui ouvre la popup de connexion. Ma propre recette : pas d'avis possible (règle du back).
// change : un avis a été donné, modifié ou supprimé (la page recharge la note de la recette).
const props = defineProps<{
  recetteId: number
  auteurId: number
}>()
const emit = defineEmits<{ change: [] }>()

const TEXTE_MAX = 2000
const api = avisDe(props.recetteId)
const compte = monCompte.lire()
const moi = compte.value?.id
const maRecette = moi === props.auteurId

// Mon avis déjà donné ; le back répond 404 s'il n'y en a pas encore (data reste vide)
const monAvis = moi && !maRecette ? (await api.get(moi)).data : ref<Avis>()

// Formulaire : ouvert pour un premier avis, ou après « Modifier »
const enModification = ref(false)
const etoiles = ref(0)
const texte = ref('')
const erreur = ref<ErreurAffichee | null>(null)
const envoiEnCours = ref(false)

function modifier() {
  etoiles.value = monAvis.value?.etoiles ?? 0
  texte.value = monAvis.value?.texte ?? ''
  enModification.value = true
}

// Une action sur mon avis : erreur affichée sous le formulaire, sinon formulaire refermé et page prévenue.
// L'action range elle-même la réponse du back dans monAvis (pas besoin de le relire).
async function agir(action: () => Promise<void>) {
  erreur.value = null
  envoiEnCours.value = true
  try {
    await action()
    enModification.value = false
    emit('change')
  } catch (e) {
    erreur.value = erreurAffichee(e)
  } finally {
    envoiEnCours.value = false
  }
}

function enregistrer() {
  const corps = { etoiles: etoiles.value, texte: texte.value.trim() || null }
  // Modification : la version lue part avec, le back refuse (409) si l'avis a changé entre-temps
  return agir(async () => {
    monAvis.value = monAvis.value
      ? await api.put(moi!, { ...corps, version: monAvis.value.version })
      : await api.post(corps)
  })
}

function supprimer() {
  return agir(async () => {
    await api.remove(moi!)
    monAvis.value = undefined
  })
}
</script>

<template>
  <section class="rounded-2xl border border-default bg-elevated p-6">
    <h3 class="mb-4 text-lg font-bold text-highlighted">
      Mon avis
    </h3>

    <div
      v-if="!compte"
      class="flex flex-col gap-3"
    >
      <p class="text-muted">
        Vous avez cuisiné cette recette ? Dites ce que vous en avez pensé.
      </p>
      <UButton
        label="Donner mon avis"
        icon="i-lucide-star"
        @click="demanderConnexion('Connecte-toi pour donner ton avis sur cette recette.')"
      />
    </div>

    <p
      v-else-if="maRecette"
      class="text-muted"
    >
      C'est votre recette : vous ne pouvez pas la noter.
    </p>

    <!-- Mon avis déjà donné, affiché tant qu'on ne le modifie pas -->
    <div
      v-else-if="monAvis && !enModification"
      class="flex flex-col gap-4"
    >
      <UiAvisCarte :avis="monAvis" />
      <div class="flex gap-2">
        <UButton
          label="Modifier"
          icon="i-lucide-pencil"
          color="neutral"
          variant="outline"
          @click="modifier"
        />
        <UButton
          label="Supprimer"
          icon="i-lucide-trash-2"
          color="neutral"
          variant="ghost"
          :loading="envoiEnCours"
          @click="supprimer"
        />
      </div>
    </div>

    <form
      v-else
      class="flex flex-col gap-4"
      @submit.prevent="enregistrer"
    >
      <UFormField
        label="Votre note"
        required
      >
        <UiAvisEtoiles
          v-model="etoiles"
          size="xl"
        />
      </UFormField>
      <UFormField
        label="Votre avis"
        :hint="`${texte.length}/${TEXTE_MAX}`"
      >
        <UTextarea
          v-model="texte"
          placeholder="Facultatif : ce qui vous a plu, ce que vous changeriez…"
          :rows="3"
          autoresize
          :maxlength="TEXTE_MAX"
          class="w-full"
        />
      </UFormField>
      <UiAlerteErreur :erreur="erreur" />
      <div class="flex gap-2">
        <UButton
          type="submit"
          :label="monAvis ? 'Enregistrer' : 'Publier mon avis'"
          icon="i-lucide-send"
          :disabled="!etoiles"
          :loading="envoiEnCours"
        />
        <UButton
          v-if="enModification"
          label="Annuler"
          color="neutral"
          variant="ghost"
          @click="enModification = false"
        />
      </div>
    </form>
  </section>
</template>
