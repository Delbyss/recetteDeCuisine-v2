import { crudPersonnes } from '~/client-api/personne/_personne'

export type { Personne } from '~/client-api/personne/_personne'

// Profils publics (pseudo, image, sans mail), en lecture seule. Pour modifier le sien : monCompte.
export const personnes = { getAll: crudPersonnes.getAll, get: crudPersonnes.get }
