<script setup lang="ts">
// Barre de recherche : le texte à gauche, les tags (#four) à droite en étiquettes, chacune avec sa croix.
// Le tout est écrit dans l'URL (?recherche=tarte&tag=four,rapide), la page le lit de là : la recherche survit
// au rechargement, au retour arrière et se partage par lien. Nouvelle recherche : retour à la première page.
const props = withDefaults(defineProps<{
  parametre: string
  parametreTags?: string
  placeholder?: string
  parametrePage?: string
}>(), { parametreTags: 'tag', placeholder: 'Rechercher', parametrePage: 'page' })

// Pause de frappe avant d'écrire dans l'URL : une requête par mot, pas par lettre
const DELAI_MS = 300

const parametres = useParametresUrl()
const ecrireUrl = useEcrireUrl(props.parametrePage)

// Recherche lue dans l'URL (tags séparés par des virgules)
function rechercheUrl(): Recherche {
  return { texte: lireTexte(parametres.value, props.parametre), tags: lireListe(parametres.value, props.parametreTags) }
}

// Valeurs de départ : celles de l'URL
const saisie = ref(rechercheUrl().texte)
const tags = ref(rechercheUrl().tags)

const recherche = (): Recherche => ({ texte: texteLibre(saisie.value), tags: tags.value })

// Recherche → URL, après la pause
let minuteur: ReturnType<typeof setTimeout> | undefined
function planifierUrl() {
  clearTimeout(minuteur)
  minuteur = setTimeout(() => {
    if (memeRecherche(recherche(), rechercheUrl())) return
    ecrireUrl({
      [props.parametre]: recherche().texte || undefined,
      [props.parametreTags]: tags.value.join(',') || undefined
    })
  }, DELAI_MS)
}

// Un #tag fini (espace ou Entrée) quitte le texte et devient une étiquette
watch(saisie, (valeur) => {
  const { reste, tags: finis } = extraireTags(valeur)
  if (finis.length) {
    tags.value = ajouterTags(tags.value, finis)
    saisie.value = reste // ce watch repart avec le texte sans le tag
    return
  }
  planifierUrl()
})
watch(tags, planifierUrl)

// Entrée : comme un espace, le mot en cours est fini
function finirMot() {
  if (saisie.value && !/\s$/.test(saisie.value)) saisie.value += ' '
}

function retirerTag(tag: string) {
  tags.value = tags.value.filter(t => t !== tag)
}

// Effacer dans une barre vide : retire la dernière étiquette
function effacer() {
  if (!saisie.value && tags.value.length) tags.value = tags.value.slice(0, -1)
}

// URL → barre : quand l'URL change sans la barre (retour arrière, lien vers l'accueil)
watch(rechercheUrl, (url) => {
  if (memeRecherche(recherche(), url)) return
  saisie.value = url.texte
  tags.value = url.tags
})
</script>

<template>
  <!-- Cadre d'un champ Nuxt UI, avec dedans : loupe, texte (champ sans bord), étiquettes des tags -->
  <div class="flex w-full items-center gap-2 rounded-md bg-default px-2.5 ring ring-accented focus-within:ring-2 focus-within:ring-primary">
    <UIcon
      name="i-lucide-search"
      class="size-5 shrink-0 text-dimmed"
    />
    <UInput
      v-model="saisie"
      variant="none"
      :placeholder="tags.length ? '' : placeholder"
      class="min-w-0 flex-1"
      :ui="{ base: 'px-0' }"
      @keydown.enter="finirMot"
      @keydown.backspace="effacer"
    />
    <UBadge
      v-for="tag in tags"
      :key="tag"
      color="primary"
      variant="soft"
      class="shrink-0 gap-1"
    >
      #{{ tag }}
      <button
        type="button"
        class="rounded-sm hover:bg-primary/20"
        :aria-label="`Retirer le tag ${tag}`"
        @click="retirerTag(tag)"
      >
        <UIcon
          name="i-lucide-x"
          class="size-3 block"
        />
      </button>
    </UBadge>
  </div>
</template>
