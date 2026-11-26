import type { components } from '~/client-api/types/api'

type ErreurBack = components['schemas']['ProblemDetail']

export interface ErreurAffichee {
  titre: string
  // Messages des champs refusés (400)
  details: string[]
}

// Erreur d'un appel au back, prête à afficher : son message (detail) et, pour un 400, les champs refusés.
// messageParStatut : texte propre à la page pour un code (connexion : 401 = identifiants faux).
// Sans réponse du back (injoignable) : message de secours.
export function erreurAffichee(e: unknown, messageParStatut: Partial<Record<number, string>> = {}): ErreurAffichee {
  const back = (e as { data?: ErreurBack }).data
  return {
    titre: (back?.status ? messageParStatut[back.status] : undefined)
      ?? back?.detail
      ?? 'Le serveur ne répond pas pour le moment, réessaie plus tard.',
    details: back?.errors?.map(champ => champ.message) ?? []
  }
}
