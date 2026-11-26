import type { Api } from '~/client-api/commun/useApi'
import { useAuth } from '~/client-api/commun/useAuth'

// Le $fetch de l'appli : adresse du back, jeton ajouté, et sur 401 un refresh puis un seul nouvel essai.
//
// _PRIVÉ, à ne pas utiliser directement : ce fichier n'est importé que par plugins/api.ts. Ailleurs, utiliser useApi().
// ( implementer et utilisation via le plugin/api, explication eventuellel dans plugins/probleme-rencontre-api.md)
export function creerApi(): Api {
  const auth = useAuth()
  const { apiBase } = useRuntimeConfig().public

  return $fetch.create({
    baseURL: apiBase,
    retry: 1,
    retryStatusCodes: [401],
    async onRequest({ options }) {
      // jeton presque expiré : renouvelé avant l'envoi (le 401 pour onResponseError reste en secours).
      if (auth.jeton.value && auth.bientotExpire()) await auth.rafraichir()
      // jeton pas vide, c'est bon, on le met dans les en-têtes
      if (auth.jeton.value) options.headers.set('Authorization', `Bearer ${auth.jeton.value}`)
    },
    async onResponseError({ response, options }) {
      // retry vaut 0 sur le nouvel essai : pas de second refresh.
      if (response.status !== 401 || !options.retry) return
      // Sans session ou refresh refusé : pas de nouvel essai, le 401 remonte.
      if (!auth.jeton.value || !(await auth.rafraichir()))
        options.retry = false
    }
  })
}
