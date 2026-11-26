import type { NitroFetchOptions } from 'nitropack'

// Options d'appel permises : tout sauf ce qui casserait le jeton, le refresh ou le relais.
export type OptionsApi = Omit<NitroFetchOptions<string>,
  | 'baseURL'
  | 'retry' | 'retryStatusCodes' | 'retryDelay'
  | 'onRequest' | 'onRequestError' | 'onResponse' | 'onResponseError'
  | 'ignoreResponseError'>

// Le $api : un $fetch qui n'accepte que les options permises.
export type Api = <T>(url: string, options?: OptionsApi) => Promise<T>

// Le $api de la bulle en cours (créé par _creerApi.ts, rangé par plugins/api.ts), à utiliser à la place de $fetch.
// À appeler au début d'une fonction (setup, factory…), jamais en haut d'un fichier : hors bulle, Nuxt lève une erreur.
export function useApi(): Api {
  return useNuxtApp().$api
}
