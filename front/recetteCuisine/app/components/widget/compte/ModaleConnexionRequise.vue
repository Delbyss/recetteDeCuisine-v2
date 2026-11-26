<script setup lang="ts">
// Popup « Connexion requise », posée une seule fois dans app.vue ; demanderConnexion() l'ouvre avec son message.
// Croix, Échap, clic à côté ou Annuler : fermée. Se connecter : page de connexion, puis retour à la page actuelle.
const etat = etatConnexionRequise()
const routeActuelle = useRoute()

function fermer() {
  etat.value.ouverte = false
}
</script>

<template>
  <UModal
    v-model:open="etat.ouverte"
    title="Connexion requise"
    :description="etat.message"
  >
    <template #footer>
      <div class="flex justify-end gap-2 w-full">
        <UButton
          label="Annuler"
          color="neutral"
          variant="outline"
          @click="fermer"
        />
        <UButton
          label="Se connecter"
          icon="i-lucide-log-in"
          :to="{ path: '/compte/connexion', query: { retour: routeActuelle.fullPath } }"
          @click="fermer"
        />
      </div>
    </template>
  </UModal>
</template>
