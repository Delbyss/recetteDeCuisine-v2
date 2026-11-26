import type { components } from '~/client-api/types/api'
import { factoryClientApiCrud } from '~/client-api/commun/factoryClientApiCrud'
import { useApi } from '~/client-api/commun/useApi'

type S = components['schemas']
type FavoriEtat = S['FavoriEtatDto']

const { getAll } = factoryClientApiCrud<{
  liste: S['PagedModelRecetteResumeDto']
  detail: never
  creation: never
  remplacement: never
  modification: never
}>('/favoris/')

// Ajoute / retire une recette de mes favoris (connecté) ; déjà fait : sans effet, pas d'erreur.
async function ajouter(recetteId: number) {
  const api = useApi()
  return await api<FavoriEtat>(`/recettes/${recetteId}/favori/`, { method: 'PUT' })
}

async function retirer(recetteId: number) {
  const api = useApi()
  return await api<FavoriEtat>(`/recettes/${recetteId}/favori/`, { method: 'DELETE' })
}

// /favoris/ : mes recettes favorites (résumés) ; ajouter / retirer passent par /recettes/{id}/favori/.
// Chaque résumé de recette dit déjà s'il est dans mes favoris (champ favori) : pas d'appel par carte.
export const favoris = { getAll, ajouter, retirer }
