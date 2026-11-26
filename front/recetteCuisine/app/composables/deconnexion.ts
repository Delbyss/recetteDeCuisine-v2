import { monCompte } from '~/client-api/personne/monCompte'

// Se déconnecter, partout pareil (bouton de la page profil, ligne du menu du compte) : texte, icône, rouge, action.
export const DECONNEXION = { label: 'Se déconnecter', icon: 'i-lucide-log-out', color: 'error' as const }

// Session oubliée, puis retour à l'accueil (les pages du compte ne sont plus accessibles)
export async function seDeconnecter() {
  await monCompte.deconnexion()
  await navigateTo('/')
}
