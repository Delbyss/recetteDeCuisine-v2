import type { MaybeRefOrGetter } from 'vue'
import { useApi, type OptionsApi } from '~/client-api/commun/useApi'

// Toutes async/await, même forme : un traitement après la réponse s'ajoute sans tout changer.
// useApi() en première ligne de chaque fonction (avant tout await) : Nuxt sait alors dans quelle bulle on est.
// Lectures : useAsyncData juste après, toujours avant tout await, sinon Nuxt perd la page en cours.

// Réglage des lectures : lazy = la page s'affiche tout de suite (pending), les données arrivent ensuite
// (équivaut à useLazyAsyncData) ; par défaut, la navigation attend les données.
export type OptionsLecture = { lazy?: boolean }

// Options d'une liste : la query peut changer (computed, ref, fonction), la liste suit alors toute seule.
export type OptionsListe = Omit<OptionsApi, 'query'> & { query?: MaybeRefOrGetter<OptionsApi['query']> }

// Lecture générique. Clé = cheminRessource + query : chaque page, tri ou filtre a sa propre case de cache.
// Clé recalculée quand la query change : useAsyncData relance alors la requête avec la nouvelle query.
export async function getAll<T>(cheminRessource: string, options?: OptionsListe, lecture?: OptionsLecture) {
  const api = useApi()
  const cle = computed(() => `${cheminRessource}?${JSON.stringify(toValue(options?.query) ?? {})}`)
  return await useAsyncData(cle, () => api<T>(cheminRessource, { ...options, query: toValue(options?.query) }), lecture)
}

// Clé avec l'id : sinon get et getAll partageraient la même case de cache.
export async function get<T>(cheminRessource: string, id: number, options?: OptionsApi, lecture?: OptionsLecture) {
  const api = useApi()
  const cheminId = `${cheminRessource}${id}/`
  return await useAsyncData(cheminId, () => api<T>(cheminId, options), lecture)
}

// Après une écriture réussie : toutes les données de cette ressource encore en cache (listes et éléments)
// sont rechargées, pour que les pages affichées se mettent à jour. Vider (clearNuxtData) les effacerait de l'écran.
// Une donnée qui n'est plus affichée est déjà retirée du cache par Nuxt : seul ce qui est à l'écran est rechargé.
// Appelé après un await : marche dans le navigateur, où se font toutes les écritures (bulle toujours ouverte).
async function rechargerCacheRessource(cheminRessource: string) {
  const cles = Object.keys(useNuxtApp().payload.data).filter(cle => cle.startsWith(cheminRessource))
  await refreshNuxtData(cles)
}

// Action (au clic) : pas de cache, la requête part à l'appel. T = réponse, E = corps envoyé.
// method et body après les options : l'appelant ne peut pas les écraser.
export async function post<T, E extends Record<string, unknown>>(cheminRessource: string, corps: E, options?: OptionsApi) {
  const api = useApi()
  const reponse = await api<T>(cheminRessource, { ...options, method: 'POST', body: corps })
  await rechargerCacheRessource(cheminRessource)
  return reponse
}

// Remplacement complet. Le corps porte la version lue (sinon 409 si quelqu'un a modifié entre-temps).
export async function put<T, E extends Record<string, unknown>>(cheminRessource: string, id: number, corps: E, options?: OptionsApi) {
  const api = useApi()
  const reponse = await api<T>(`${cheminRessource}${id}/`, { ...options, method: 'PUT', body: corps })
  await rechargerCacheRessource(cheminRessource)
  return reponse
}

// Modification partielle : seuls les champs envoyés changent (version comprise, comme pour put).
export async function patch<T, E extends Record<string, unknown>>(cheminRessource: string, id: number, corps: E, options?: OptionsApi) {
  const api = useApi()
  const reponse = await api<T>(`${cheminRessource}${id}/`, { ...options, method: 'PATCH', body: corps })
  await rechargerCacheRessource(cheminRessource)
  return reponse
}

// Cache mis à jour seulement après un DELETE réussi : en cas d'erreur, l'élément reste affiché.
// L'élément supprimé est d'abord retiré du cache (le recharger donnerait un 404), puis le reste est rechargé.
export async function remove<T>(cheminRessource: string, id: number, options?: OptionsApi) {
  const api = useApi()
  const cheminId = `${cheminRessource}${id}/`
  const reponse = await api<T>(cheminId, { ...options, method: 'DELETE' })
  clearNuxtData(cheminId)
  await rechargerCacheRessource(cheminRessource)
  return reponse
}

// Types d'une ressource : liste = réponse de getAll (une page), detail = réponse de get/post/put/patch,
// creation / remplacement / modification = corps de post / put / patch (never si le back ne le propose pas).
export type TypesRessource = {
  liste: unknown
  detail: unknown
  creation: Record<string, unknown>
  remplacement: Record<string, unknown>
  modification: Record<string, unknown>
}

// Toutes les opérations pour une ressource ; chaque ressource ne garde que celles que le back propose.
export function factoryClientApiCrud<R extends TypesRessource>(cheminRessource: string) {
  return {
    getAll: (options?: OptionsListe, lecture?: OptionsLecture) => getAll<R['liste']>(cheminRessource, options, lecture),
    get: (id: number, options?: OptionsApi, lecture?: OptionsLecture) => get<R['detail']>(cheminRessource, id, options, lecture),
    post: (corps: R['creation'], options?: OptionsApi) => post<R['detail'], R['creation']>(cheminRessource, corps, options),
    put: (id: number, corps: R['remplacement'], options?: OptionsApi) =>
      put<R['detail'], R['remplacement']>(cheminRessource, id, corps, options),
    patch: (id: number, corps: R['modification'], options?: OptionsApi) =>
      patch<R['detail'], R['modification']>(cheminRessource, id, corps, options),
    remove: (id: number, options?: OptionsApi) => remove<undefined>(cheminRessource, id, options) // 204 : pas de contenu
  }
}
