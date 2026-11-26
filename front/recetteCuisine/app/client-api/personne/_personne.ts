import type { components } from '~/client-api/types/api'
import { factoryClientApiCrud } from '~/client-api/commun/factoryClientApiCrud'

type S = components['schemas']

export type Personne = S['PersonneLectureDto']
export type PersonneInscription = S['PersonneInscriptionDto']
export type PersonneEcriture = S['PersonneEcritureDto']
export type PersonneModification = S['PersonneModificationDto']

// _ = privé : importé seulement par personne.ts (profils publics) et monCompte.ts (mon profil).
// /personnes/ : post = inscription ; put / patch sur soi seulement (403 sinon) ; pas de suppression de compte.
// Cas particulier à faire : mot de passe (PUT {id}/mot-de-passe/, 501 pour l'instant).
export const crudPersonnes = factoryClientApiCrud<{
  liste: S['PagedModelPersonneLectureDto']
  detail: Personne
  creation: PersonneInscription
  remplacement: PersonneEcriture
  modification: PersonneModification
}>('/personnes/')
