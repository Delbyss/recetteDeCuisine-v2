import type { components } from '~/client-api/types/api'
import { factoryClientApiCrud } from '~/client-api/commun/factoryClientApiCrud'

type S = components['schemas']

export type Avis = S['AvisLectureDto']
export type AvisEcriture = S['AvisEcritureDto']

// /recettes/{id}/avis/ : les avis d'une recette (note de 1 à 5, texte facultatif, un par personne).
// L'avis de la personne P : get(P), put(P, …), remove(P) ; donner le mien : post(…).
// Après une écriture, les avis de cette recette encore affichés sont rechargés (factory).
export function avisDe(recetteId: number) {
  return factoryClientApiCrud<{
    liste: S['PagedModelAvisLectureDto']
    detail: Avis
    creation: AvisEcriture
    remplacement: AvisEcriture
    modification: S['AvisModificationDto']
  }>(`/recettes/${recetteId}/avis/`)
}
