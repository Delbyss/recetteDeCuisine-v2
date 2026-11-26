<script setup lang="ts">
import { recettes, type RecetteResume } from '~/client-api/recette'
import { monCompte } from '~/client-api/personne/monCompte'

// Mes recettes, publiques et privées, les plus récentes d'abord (10 par page, ?page= dans l'URL), avec leurs actions :
// voir, modifier (pas si elle est figée par des avis), rendre publique ou privée, supprimer (après confirmation).
// Après une action, la liste se recharge seule (le client-api recharge les recettes affichées).
const PAR_PAGE = 10

const compte = monCompte.lire()
const parametres = useParametresUrl()
const query = computed(() => ({
  auteurId: compte.value?.id,
  size: PAR_PAGE,
  page: lirePage(parametres.value, 'page') - 1,
  sort: 'id,desc'
}))
const { data } = await recettes.getAll({ query })

const toast = useToast()
const actionEnCours = ref<number>()

// Une action sur une recette : bouton en attente pendant l'appel, message en cas de refus du back
async function agir(recette: RecetteResume, action: () => Promise<unknown>, reussite: string) {
  actionEnCours.value = recette.id
  try {
    await action()
    toast.add({ title: reussite, color: 'success', icon: 'i-lucide-check' })
  } catch (e) {
    toast.add({ title: erreurAffichee(e).titre, color: 'error', icon: 'i-lucide-circle-alert' })
  } finally {
    actionEnCours.value = undefined
  }
}

// Publique ↔ privée : permis même pour une recette figée. La version lue part avec (409 si elle a changé).
function basculerEtat(recette: RecetteResume) {
  const etat = recette.etat === 'PUBLIC' ? 'PRIVE' : 'PUBLIC'
  return agir(recette, () => recettes.patch(recette.id!, { version: recette.version, etat }),
    etat === 'PUBLIC' ? 'Recette publiée.' : 'Recette rendue privée.')
}

// Suppression : la recette choisie ouvre la fenêtre de confirmation
const aSupprimer = ref<RecetteResume>()

async function supprimer() {
  const recette = aSupprimer.value
  if (!recette) return
  aSupprimer.value = undefined
  await agir(recette, () => recettes.remove(recette.id!), 'Recette supprimée.')
}
</script>

<template>
  <div class="flex flex-col gap-4">
    <div
      v-if="data && !data.content?.length"
      class="flex flex-col items-start gap-4 rounded-2xl border border-dashed border-accented p-8"
    >
      <p class="text-muted">
        Vous n'avez pas encore de recette.
      </p>
      <UButton
        label="Créer ma première recette"
        icon="i-lucide-plus"
        to="/recette/nouvelle"
      />
    </div>

    <UiRecetteLigne
      v-for="recette in data?.content ?? []"
      :key="recette.id"
      :recette="recette"
    >
      <template #actions>
        <UButton
          icon="i-lucide-eye"
          color="neutral"
          variant="ghost"
          :to="`/recette/${recette.id}`"
          aria-label="Voir"
          title="Voir"
        />
        <UButton
          icon="i-lucide-pencil"
          color="neutral"
          variant="ghost"
          :to="`/recette/${recette.id}/modifier`"
          :disabled="!!recette.nombreAvis"
          aria-label="Modifier"
          :title="recette.nombreAvis ? 'Figée : elle a reçu des avis' : 'Modifier'"
        />
        <UButton
          :label="recette.etat === 'PUBLIC' ? 'Rendre privée' : 'Publier'"
          :icon="recette.etat === 'PUBLIC' ? 'i-lucide-lock' : 'i-lucide-send'"
          color="neutral"
          variant="outline"
          :loading="actionEnCours === recette.id"
          @click="basculerEtat(recette)"
        />
        <UButton
          icon="i-lucide-trash-2"
          color="neutral"
          variant="ghost"
          aria-label="Supprimer"
          title="Supprimer"
          @click="aSupprimer = recette"
        />
      </template>
    </UiRecetteLigne>

    <WidgetPaginationUrl
      :total="data?.page?.totalElements ?? 0"
      :par-page="PAR_PAGE"
    />

    <UModal
      :open="!!aSupprimer"
      title="Supprimer la recette ?"
      :description="`« ${aSupprimer?.titre} » sera supprimée définitivement, avec ses avis et ses commentaires.`"
      :ui="{ footer: 'justify-end' }"
      @update:open="ouverte => { if (!ouverte) aSupprimer = undefined }"
    >
      <template #footer>
        <UButton
          label="Annuler"
          color="neutral"
          variant="outline"
          @click="aSupprimer = undefined"
        />
        <UButton
          label="Supprimer"
          icon="i-lucide-trash-2"
          color="error"
          @click="supprimer"
        />
      </template>
    </UModal>
  </div>
</template>
