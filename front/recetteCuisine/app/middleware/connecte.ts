import { monCompte } from '~/client-api/personne/monCompte'

// Page réservée aux personnes connectées : à déclarer dans la page, definePageMeta({ middleware: 'connecte' }).
// Pas connecté : direction la connexion, avec la page demandée dans ?retour= pour y revenir ensuite.
// Session prête à temps : Nuxt lance ce contrôle après le plugin session (jeton récupéré au rechargement).
// Confort seulement : c'est le back qui refuse vraiment (401 / 403).
export default defineNuxtRouteMiddleware((vers) => {
  if (!monCompte.estConnecte) {
    return navigateTo({ path: '/compte/connexion', query: { retour: vers.fullPath } })
  }
})
