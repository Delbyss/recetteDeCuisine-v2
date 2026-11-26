<script setup lang="ts">
import { useObjectUrl } from '@vueuse/core'
import { recettes, type Recette } from '~/client-api/recette'
import { images } from '~/client-api/image'
import { monCompte } from '~/client-api/personne/monCompte'

// Éditeur de recette, pour la créer (sans prop) ou la modifier (recette) : le formulaire à gauche ; à droite la
// carte en direct, l'avancement et les boutons ; l'aperçu affiche la recette avec le même composant que sa page.
// Enregistrement : la nouvelle photo d'abord (s'il y en a une), puis la recette ; ensuite, sa page s'ouvre.
const props = defineProps<{ recette?: Recette }>()

const saisie = ref(props.recette ? depuisRecette(props.recette) : saisieVide())
const compte = monCompte.lire()

// Recette déjà notée : le back refuse de changer son contenu (409), seul son état peut encore changer
const figee = computed(() => (props.recette?.nombreAvis ?? 0) > 0)

// Photo affichée : la nouvelle choisie (adresse locale, rien n'est envoyé avant l'enregistrement),
// sinon celle déjà enregistrée, sinon l'image par défaut
const urlPhoto = useObjectUrl(computed(() => saisie.value.photo))
const image = computed(() => urlPhoto.value ?? images.urlRecette(saisie.value.imgFichier))

const auteur = computed(() => compte.value
  ? { pseudo: compte.value.pseudo, image: images.urlProfil(compte.value.imgFichier) }
  : undefined)
const apercu = computed(() => versRecetteAffichee(saisie.value, image.value, auteur.value))
const carte = computed(() => versCarte(saisie.value, compte.value ?? undefined))

// Avancement : les sections essentielles comptent dans le pourcentage, les autres sont signalées
const sections = computed(() => progression(saisie.value))
const pourcentage = computed(() => {
  const essentielles = sections.value.filter(section => section.essentielle)
  return Math.round(100 * essentielles.filter(section => section.faite).length / essentielles.length)
})

const apercuOuvert = ref(false)
const manques = ref<string[]>([])
const erreurBack = ref<ErreurAffichee | null>(null)
const envoiEnCours = ref(false)
const toast = useToast()

// Nouvelle photo envoyée une seule fois : si la recette est refusée puis renvoyée, on réutilise la même image.
// Pas de nouvelle photo : celle déjà enregistrée (ou aucune).
let photoEnvoyee: { fichier: File, id: number } | undefined
async function idPhoto() {
  const fichier = saisie.value.photo
  if (!fichier) return saisie.value.imgId
  if (photoEnvoyee?.fichier !== fichier) photoEnvoyee = { fichier, id: (await images.envoyer(fichier)).id! }
  return photoEnvoyee.id
}

// Vérifie, envoie (création ou remplacement), puis ouvre la page de la recette. PUBLIC = publier, PRIVE = pour soi.
async function enregistrer(etat: 'PUBLIC' | 'PRIVE') {
  manques.value = erreursSaisie(saisie.value)
  erreurBack.value = null
  if (manques.value.length) {
    apercuOuvert.value = false
    return
  }
  envoiEnCours.value = true
  try {
    const corps = versRecetteEcriture(saisie.value, await idPhoto(), etat)
    // Modification : la version lue part avec, le back refuse (409) si la recette a changé entre-temps
    const enregistree = props.recette
      ? await recettes.put(props.recette.id!, { ...corps, version: props.recette.version })
      : await recettes.post(corps)
    toast.add({
      title: etat === 'PUBLIC' ? 'Recette publiée !' : 'Recette enregistrée, visible par vous seul.',
      color: 'success',
      icon: 'i-lucide-check'
    })
    await navigateTo(`/recette/${enregistree.id}`)
  } catch (e) {
    erreurBack.value = erreurAffichee(e)
    apercuOuvert.value = false
  } finally {
    envoiEnCours.value = false
  }
}
</script>

<template>
  <UAlert
    v-if="figee"
    color="warning"
    icon="i-lucide-lock"
    title="Cette recette a déjà reçu des avis"
    description="Son contenu est figé : seul son état (publique ou privée) peut encore changer, depuis Mes recettes."
    class="mb-8"
  />

  <div class="grid items-start gap-8 lg:grid-cols-[minmax(0,1fr)_22rem]">
    <SectionRecetteFormulaire v-model="saisie" />

    <aside class="flex flex-col gap-6 lg:sticky lg:top-32">
      <WidgetRecetteCarte
        :recette="carte"
        :image="image"
        apercu
      />

      <div class="rounded-2xl border border-default bg-elevated p-5">
        <div class="mb-2 flex items-center justify-between font-medium">
          <span>Progression</span>
          <span>{{ pourcentage }} %</span>
        </div>
        <UProgress
          :model-value="pourcentage"
          size="sm"
        />
        <ul class="mt-4 flex flex-col gap-2 text-sm">
          <li
            v-for="section in sections"
            :key="section.label"
            class="flex items-center gap-2"
          >
            <UIcon
              :name="section.faite ? 'i-lucide-circle-check' : 'i-lucide-circle'"
              class="size-5 shrink-0"
              :class="section.faite ? 'text-secondary' : 'text-dimmed'"
            />
            <span class="flex-1">{{ section.label }}</span>
            <span
              v-if="!section.essentielle"
              class="text-xs text-dimmed"
            >Facultatif</span>
          </li>
        </ul>
      </div>

      <UAlert
        v-if="manques.length"
        color="error"
        icon="i-lucide-circle-alert"
        title="Il manque quelques éléments"
      >
        <template #description>
          <ul class="list-disc pl-4">
            <li
              v-for="manque in manques"
              :key="manque"
            >
              {{ manque }}
            </li>
          </ul>
        </template>
      </UAlert>
      <UiAlerteErreur :erreur="erreurBack" />

      <UButton
        label="Prévisualiser la recette"
        icon="i-lucide-eye"
        variant="soft"
        size="xl"
        block
        @click="apercuOuvert = true"
      />
      <div class="grid grid-cols-2 gap-2">
        <UButton
          label="Garder privée"
          icon="i-lucide-lock"
          color="neutral"
          variant="outline"
          block
          :loading="envoiEnCours"
          @click="enregistrer('PRIVE')"
        />
        <UButton
          label="Publier"
          icon="i-lucide-send"
          block
          :loading="envoiEnCours"
          @click="enregistrer('PUBLIC')"
        />
      </div>
    </aside>
  </div>

  <!-- Aperçu : la recette telle que sa page l'affichera, avec les mêmes boutons d'enregistrement -->
  <UModal
    v-model:open="apercuOuvert"
    title="Aperçu de la recette"
    description="Telle que vos lecteurs la découvriront."
    :ui="{ content: 'sm:max-w-6xl', footer: 'justify-end' }"
  >
    <template #body>
      <SectionRecetteDetail :recette="apercu" />
    </template>
    <template #footer>
      <UButton
        label="Continuer l'édition"
        icon="i-lucide-pencil"
        color="neutral"
        variant="outline"
        @click="apercuOuvert = false"
      />
      <UButton
        label="Garder privée"
        icon="i-lucide-lock"
        color="neutral"
        variant="outline"
        :loading="envoiEnCours"
        @click="enregistrer('PRIVE')"
      />
      <UButton
        label="Publier"
        icon="i-lucide-send"
        :loading="envoiEnCours"
        @click="enregistrer('PUBLIC')"
      />
    </template>
  </UModal>
</template>
