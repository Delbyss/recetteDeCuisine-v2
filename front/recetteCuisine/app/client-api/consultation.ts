import type { components } from '~/client-api/types/api'
import { factoryClientApiCrud } from '~/client-api/commun/factoryClientApiCrud'

type S = components['schemas']

export type Consultation = S['ConsultationLectureDto']

const { getAll, get } = factoryClientApiCrud<{
  liste: S['PagedModelConsultationLectureDto']
  detail: Consultation
  creation: never
  remplacement: never
  modification: never
}>('/consultations/')

// /consultations/ : mes vues, lecture seule ; get(id) prend l'id de la recette.
export const consultations = { getAll, get }
