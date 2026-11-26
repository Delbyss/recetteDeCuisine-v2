import { creerApi } from '~/client-api/commun/_creerApi'

// Une bulle = une appli Nuxt : une seule dans le navigateur, une par visite sur le serveur.
// Nuxt exécute ce plugin dans chaque bulle : chacune reçoit son propre $api, relié à son propre jeton.
// Tout le code est dans client-api/ ; ce fichier ne fait que le ranger dans la bulle (useNuxtApp().$api).
export default defineNuxtPlugin(() => {
  return { provide: { api: creerApi() } }
})

// Note perso, j'ai perdu pas mal de temps sur un problème, explication dans "probleme-rencontre-api.md".
