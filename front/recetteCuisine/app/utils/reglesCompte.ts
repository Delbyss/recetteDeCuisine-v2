import type { FormError } from '@nuxt/ui'

// Règles des formulaires de compte, les mêmes que le back (Personne, PersonneInscriptionDto) :
// la personne est prévenue avant l'envoi. Chaque règle renvoie le message d'erreur, ou undefined si tout va bien.
const PSEUDO_MAX = 50
export const MOT_DE_PASSE_MIN = 8
const MOT_DE_PASSE_MAX = 72
const MAIL_VALIDE = /^\S+@\S+\.\S+$/

export function erreurPseudo(pseudo = '') {
  const texte = pseudo.trim()
  if (!texte) return 'Pseudo obligatoire.'
  if (/\s/.test(texte)) return 'Le pseudo ne doit pas contenir d\'espace.'
  if (texte.length > PSEUDO_MAX) return `Le pseudo ne doit pas dépasser ${PSEUDO_MAX} caractères.`
  return undefined
}

export function erreurMail(mail = '') {
  if (!mail.trim()) return 'Adresse mail obligatoire.'
  if (!MAIL_VALIDE.test(mail.trim())) return 'Adresse mail invalide.'
  return undefined
}

// Mot de passe choisi à l'inscription (à la connexion, il suffit qu'il soit rempli)
export function erreurNouveauMotDePasse(motDePasse = '') {
  if (motDePasse.length < MOT_DE_PASSE_MIN || motDePasse.length > MOT_DE_PASSE_MAX) {
    return `Le mot de passe doit contenir entre ${MOT_DE_PASSE_MIN} et ${MOT_DE_PASSE_MAX} caractères.`
  }
  return undefined
}

// { champ: message ou undefined } → erreurs du formulaire (UForm), champs valides retirés
export function erreursFormulaire(messages: Record<string, string | undefined>): FormError[] {
  return Object.entries(messages).flatMap(([name, message]) => message ? [{ name, message }] : [])
}
