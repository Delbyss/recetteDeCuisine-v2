<script setup lang="ts">
// Bouton « Se déconnecter » (rouge, sur le fond du thème) ; même texte et même action que la ligne du menu du compte.
</script>

<template>
  <UButton
    v-bind="DECONNEXION"
    variant="outline"
    class="bg-default"
    @click="seDeconnecter"
  />
</template>
