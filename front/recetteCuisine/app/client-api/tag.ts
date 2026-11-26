import type { components } from '~/client-api/types/api'
import { factoryClientApiCrud } from '~/client-api/commun/factoryClientApiCrud'

type S = components['schemas']

export type Tag = S['TagLectureDto']

const { getAll, get } = factoryClientApiCrud<{
  liste: S['PagedModelTagLectureDto']
  detail: Tag
  creation: never
  remplacement: never
  modification: never
}>('/tags/')

// /tags/ : lecture seule (les tags sont gérés par les recettes). getAll({ query: { nom } }) = autocomplétion.
export const tags = { getAll, get }
