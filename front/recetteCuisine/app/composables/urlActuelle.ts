import type { LocationQuery } from 'vue-router'

// L'URL actuelle, lue et écrite par Vue Router (pas en JavaScript simple : sinon la route, et tout ce qui la lit,
// ne verrait pas le changement). À appeler en haut du composant ; la lecture des valeurs se fait avec les utils
// de parametresUrl (lireTexte, lirePage…).

// Changements d'URL : nom du paramètre → nouvelle valeur ; undefined = paramètre retiré
export type ChangementsUrl = Record<string, string | undefined>

// Paramètres de l'URL actuelle (?recherche=tarte&page=3), suivis : un computed qui les lit se recalcule seul
export function useParametresUrl() {
  const route = useRoute()
  return computed<LocationQuery>(() => route.query)
}

// Renvoie la fonction qui écrit dans l'URL : change ces paramètres, garde les autres.
// Par défaut, la liste a changé : retour à la première page (parametrePage retiré, sauf s'il fait partie des
// changements) et adresse remplacée dans l'historique. historique : true (pagination) = nouvelle entrée,
// le retour arrière y revient.
export function useEcrireUrl(parametrePage = 'page') {
  const route = useRoute()
  return (changements: ChangementsUrl, { historique = false } = {}) =>
    navigateTo({ query: { ...route.query, [parametrePage]: undefined, ...changements } }, { replace: !historique })
}
