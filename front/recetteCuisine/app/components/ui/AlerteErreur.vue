<script setup lang="ts">
// Erreur du back au-dessus du bouton d'un formulaire : son message, puis les champs refusés.
defineProps<{ erreur: ErreurAffichee | null }>()
</script>

<template>
  <UAlert
    v-if="erreur"
    color="error"
    icon="i-lucide-circle-alert"
    :title="erreur.titre"
    :description="erreur.details.join(' · ') || undefined"
  />
</template>
