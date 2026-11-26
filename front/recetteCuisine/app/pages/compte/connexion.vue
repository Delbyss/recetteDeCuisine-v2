<script setup lang="ts">
definePageMeta({ breadcrumb: 'Connexion' })

// Une fois connecté : retour à la page demandée (?retour=), sinon l'accueil
const destination = lireRetour(useParametresUrl().value)
const allerApresConnexion = () => navigateTo(destination)
</script>

<template>
  <section class="max-w-sm mx-auto">
    <SectionCompteFormulaireConnexion @fin="allerApresConnexion" />
  </section>
</template>
