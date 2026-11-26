import type { components } from '~/client-api/types/api'
import { factoryClientApiCrud } from '~/client-api/commun/factoryClientApiCrud'

type S = components['schemas']

export type RecetteResume = S['RecetteResumeDto']
export type Recette = S['RecetteLectureDto']
export type RecetteEcriture = S['RecetteEcritureDto']
export type RecetteModification = S['RecetteModificationDto']

// /recettes/ : toutes les opérations. Cas particuliers à faire : vue (POST {id}/vue/), favori.
export const recettes = factoryClientApiCrud<{
  liste: S['PagedModelRecetteResumeDto']
  detail: Recette
  creation: RecetteEcriture
  remplacement: RecetteEcriture
  modification: RecetteModification
}>('/recettes/')
