<script setup lang="ts">
import { images } from '~/client-api/image'
import { tags } from '~/client-api/tag'

// Formulaire d'une recette (création ou modification), en blocs numérotés. Il ne fait que remplir la saisie
// (v-model) : l'éditeur s'occupe de l'aperçu, de la vérification et de l'envoi.
const saisie = defineModel<SaisieRecette>({ required: true })

const L = LIMITES_RECETTE

// Tags proposés : les plus utilisés du site (le back les trie par nombre de recettes publiques)
const { data: tagsPopulaires } = await tags.getAll({ query: { size: 16 } }, { lazy: true })
const suggestionsTags = computed(() => tagsPopulaires.value?.content?.map(tag => tag.nom) ?? [])

const tempsTotal = computed(() =>
  (saisie.value.preparationMinutes ?? 0) + (saisie.value.cuissonMinutes ?? 0) + (saisie.value.reposMinutes ?? 0))

const DUREES = [
  { cle: 'preparationMinutes', label: 'Préparation', icon: 'i-lucide-chef-hat', aide: 'Découpe, mélange, dressage…' },
  { cle: 'cuissonMinutes', label: 'Cuisson', icon: 'i-lucide-flame', aide: 'Four, plaque, vapeur…' },
  { cle: 'reposMinutes', label: 'Repos', icon: 'i-lucide-hourglass', aide: 'Pâte, marinade, frigo…' }
] as const

// « 1 étape », « 3 étapes »
const textePluriel = (nombre: number, mot: string) => `${nombre} ${mot}${nombre > 1 ? 's' : ''}`
</script>

<template>
  <div class="flex flex-col gap-6">
    <UiFormulaireBloc
      :numero="1"
      titre="Informations générales"
      icon="i-lucide-notebook-pen"
      importance="essentiel"
      description="Ce que l'on voit en premier : donnez envie en quelques mots."
    >
      <div class="flex flex-col gap-6">
        <UFormField
          label="Titre de la recette"
          required
          :hint="`${saisie.titre.length}/${L.titreMax}`"
        >
          <UInput
            v-model="saisie.titre"
            placeholder="Ex. : Tarte fine aux pommes et caramel au beurre salé"
            size="xl"
            :maxlength="L.titreMax"
            class="w-full"
          />
        </UFormField>
        <UFormField
          label="Description courte"
          help="Affichée sous le titre et sur les cartes de recette."
        >
          <UTextarea
            v-model="saisie.description"
            placeholder="En une ou deux phrases : ce qui la rend irrésistible."
            :rows="3"
            autoresize
            :maxlength="L.descriptionMax"
            class="w-full"
          />
        </UFormField>
        <UFormField
          label="Catégorie"
          required
        >
          <WidgetFormulaireChoixCategorie v-model="saisie.categorie" />
        </UFormField>
      </div>
    </UiFormulaireBloc>

    <UiFormulaireBloc
      :numero="2"
      titre="Photo principale"
      icon="i-lucide-camera"
      importance="conseille"
      description="C'est elle qui donne envie de cliquer : choisissez votre plus beau cliché."
    >
      <div class="grid gap-6 md:grid-cols-[1fr_14rem]">
        <div class="flex flex-col gap-4">
          <!-- Photo déjà enregistrée (modification) : visible tant qu'aucune nouvelle n'est choisie -->
          <div
            v-if="saisie.imgId && !saisie.photo"
            class="flex flex-col gap-3"
          >
            <img
              :src="images.urlRecette(saisie.imgFichier)"
              alt="Photo actuelle de la recette"
              class="aspect-video w-full rounded-xl object-cover"
            >
            <div class="flex flex-wrap gap-2">
              <UButton
                label="Retirer la photo"
                icon="i-lucide-trash-2"
                color="neutral"
                variant="outline"
                @click="saisie.imgId = undefined; saisie.imgFichier = undefined"
              />
              <span class="self-center text-sm text-muted">ou déposez-en une nouvelle ci-dessous pour la
                remplacer.</span>
            </div>
          </div>
          <UFileUpload
            v-model="saisie.photo"
            accept="image/png,image/jpeg,image/webp,image/gif"
            label="Déposez votre photo ici"
            description="ou cliquez pour la choisir · JPG, PNG, WebP ou GIF, 5 Mo maximum"
            icon="i-lucide-image-plus"
            class="min-h-56 w-full"
          />
        </div>
        <aside class="rounded-xl bg-encart p-4 text-sm">
          <p class="mb-3 text-xs font-medium tracking-wide text-muted uppercase">
            Pour une photo qui donne faim
          </p>
          <ul class="flex flex-col gap-3">
            <li class="flex gap-2">
              <UIcon
                name="i-lucide-sun"
                class="mt-0.5 shrink-0 text-primary"
              />Lumière naturelle, près d'une fenêtre,
              sans flash.
            </li>
            <li class="flex gap-2">
              <UIcon
                name="i-lucide-crop"
                class="mt-0.5 shrink-0 text-primary"
              />Format paysage, plat bien centré.
            </li>
            <li class="flex gap-2">
              <UIcon
                name="i-lucide-utensils-crossed"
                class="mt-0.5 shrink-0 text-primary"
              />Une assiette servie, prête
              à déguster.
            </li>
          </ul>
        </aside>
      </div>
    </UiFormulaireBloc>

    <UiFormulaireBloc
      :numero="3"
      titre="Temps & portions"
      icon="i-lucide-clock"
      importance="essentiel"
      description="Saisissez les durées en minutes, le temps total se calcule tout seul."
    >
      <div class="grid gap-4 sm:grid-cols-3">
        <div
          v-for="duree in DUREES"
          :key="duree.cle"
          class="rounded-xl border border-default p-4"
        >
          <p class="mb-3 flex items-center gap-2 font-medium">
            <UIcon
              :name="duree.icon"
              class="text-primary"
            />
            {{ duree.label }}
            <span class="text-xs font-normal text-muted">min</span>
          </p>
          <UInputNumber
            v-model="saisie[duree.cle]"
            :min="0"
            :max="L.dureeMax"
            :step="5"
            :step-snapping="false"
            placeholder="0"
            class="w-full"
          />
          <p class="mt-2 text-xs text-muted">
            {{ duree.aide }}
          </p>
        </div>
      </div>
      <div class="mt-4 grid gap-4 sm:grid-cols-[1fr_16rem]">
        <div class="rounded-xl bg-olive-900 p-5 text-white">
          <p class="text-xs font-medium tracking-wide text-white/70 uppercase">
            Temps total
          </p>
          <p class="mt-1 text-3xl font-bold">
            {{ formaterDuree(tempsTotal) || '0 min' }}
          </p>
        </div>
        <div class="rounded-xl border border-default p-4">
          <p class="mb-3 flex items-center gap-2 font-medium">
            <UIcon
              name="i-lucide-users"
              class="text-primary"
            />
            Portions <span class="text-error">*</span>
          </p>
          <UInputNumber
            v-model="saisie.portions"
            :min="1"
            :max="L.portionsMax"
            class="w-full"
          />
        </div>
      </div>
    </UiFormulaireBloc>

    <UiFormulaireBloc
      :numero="4"
      titre="Ingrédients"
      icon="i-lucide-shopping-basket"
      importance="essentiel"
      description="Une ligne par ingrédient, avec sa quantité : « 250 g de farine », « sel, poivre »."
      :compteur="textePluriel(nombreLignes(saisie.ingredients), 'ingrédient')"
    >
      <WidgetFormulaireListeTextes
        v-model="saisie.ingredients"
        placeholder="Ex. : 250 g de farine T55"
        label-ajout="Ajouter un ingrédient"
        :max="L.ingredients"
      />
    </UiFormulaireBloc>

    <UiFormulaireBloc
      :numero="5"
      titre="Étapes de préparation"
      icon="i-lucide-list-ordered"
      importance="essentiel"
      description="Une action par étape, avec les durées et températures utiles."
      :compteur="textePluriel(nombreLignes(saisie.etapes), 'étape')"
    >
      <WidgetFormulaireListeTextes
        v-model="saisie.etapes"
        placeholder="Ex. : Préchauffez le four à 180 °C…"
        label-ajout="Ajouter une étape"
        :max="L.etapes"
        numerotee
        multiligne
      />
    </UiFormulaireBloc>

    <UiFormulaireBloc
      :numero="6"
      titre="Ustensiles"
      icon="i-lucide-utensils-crossed"
      importance="facultatif"
      description="Pour sortir le bon matériel avant de commencer."
    >
      <WidgetFormulaireChoixPastilles
        v-model="saisie.ustensiles"
        placeholder="Ajouter un ustensile (ex. fouet), puis Entrée"
        :suggestions="SUGGESTIONS_USTENSILES"
        :max="L.ustensiles"
      />
    </UiFormulaireBloc>

    <UiFormulaireBloc
      :numero="7"
      titre="Tags"
      icon="i-lucide-tags"
      importance="facultatif"
      description="Régime, saison, occasion… pour que la recette soit facile à retrouver."
      :compteur="`${saisie.tags.length}/${L.tags}`"
    >
      <WidgetFormulaireChoixPastilles
        v-model="saisie.tags"
        placeholder="Ajouter un tag, puis Entrée"
        :suggestions="suggestionsTags"
        :max="L.tags"
      />
    </UiFormulaireBloc>

    <UiFormulaireBloc
      :numero="8"
      titre="Conseils & astuces"
      icon="i-lucide-lightbulb"
      importance="facultatif"
      description="Le petit plus qui fait la différence : astuce, variante, conservation…"
    >
      <UFormField
        label="Le conseil du chef"
        help="Affiché dans un encadré à la fin de la recette."
        :hint="`${saisie.conseils.length}/${L.conseilsMax}`"
      >
        <UTextarea
          v-model="saisie.conseils"
          placeholder="Ex. : Pour une pâte encore plus croustillante, précuisez-la 10 minutes à blanc."
          :rows="3"
          autoresize
          :maxlength="L.conseilsMax"
          class="w-full"
        />
      </UFormField>
    </UiFormulaireBloc>
  </div>
</template>
