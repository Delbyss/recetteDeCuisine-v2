import { monCompte } from '~/client-api/personne/monCompte'

// Actions réservées aux personnes connectées (favori, avis, commentaire…), sans « if » dans chaque page.

// Connecté : action ; sinon : sinon (le plus souvent demanderConnexion).
export function siConnecte(action: () => unknown, sinon: () => unknown) {
  return monCompte.estConnecte ? action() : sinon()
}

// État de la popup « Connexion requise », partagé par tout le site : une seule popup, posée dans app.vue.
export function etatConnexionRequise() {
  return useState('connexion-requise', () => ({ ouverte: false, message: '' }))
}

// Ouvre la popup avec ce message ; elle propose de se connecter (puis de revenir ici) ou d'annuler.
export function demanderConnexion(message: string) {
  etatConnexionRequise().value = { ouverte: true, message }
}
