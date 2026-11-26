import { useAuth } from '~/client-api/commun/useAuth'

// Après un rechargement, la mémoire est vide mais le cookie reste : on récupère un jeton.
export default defineNuxtPlugin(async () => {
  await useAuth().rafraichir()
})
