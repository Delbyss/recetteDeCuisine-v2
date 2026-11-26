<script setup lang="ts">
import { monCompte } from '~/client-api/personne/monCompte'

definePageMeta({ breadcrumb: 'Créer un compte' })

// Compte créé (connecté d'office), ou déjà connecté : retour à la page demandée (?retour=), sinon l'accueil
const destination = lireRetour(useParametresUrl().value)
const allerApresInscription = () => navigateTo(destination)
if (monCompte.estConnecte) await allerApresInscription()
</script>

<template>
  <section class="max-w-sm mx-auto">
    <SectionCompteFormulaireInscription @fin="allerApresInscription" />
  </section>
</template>
