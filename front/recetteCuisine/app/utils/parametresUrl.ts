import type { LocationQuery } from 'vue-router'

// Lecture des paramètres d'une URL (ce qui suit le « ? », déjà découpé en objet par Vue Router) : JavaScript simple.
// Dans une URL tout est du texte : chaque fonction rend la forme voulue, ou une valeur par défaut si le paramètre
// est absent, répété ou invalide.

// recherche=tarte → 'tarte' ; absent ou répété → ''
export function lireTexte(parametres: LocationQuery, nom: string): string {
  const valeur = parametres[nom]
  return typeof valeur === 'string' ? valeur : ''
}

// portions=4 → 4 ; absent ou pas un nombre → undefined
export function lireNombre(parametres: LocationQuery, nom: string): number | undefined {
  const texte = lireTexte(parametres, nom)
  const nombre = Number(texte)
  return texte && Number.isFinite(nombre) ? nombre : undefined
}

// page=3 → 3 ; absent, pas un entier ou inférieur à 1 → 1
export function lirePage(parametres: LocationQuery, nom: string): number {
  const numero = lireNombre(parametres, nom)
  return numero !== undefined && Number.isInteger(numero) && numero >= 1 ? numero : 1
}

// retour=/recette/5 → '/recette/5' : page où revenir après la connexion ou l'inscription (posée par le middleware
// connecte). Seulement un chemin de ce site (« /… », pas « //autre-site ») : un lien piégé ne peut pas envoyer
// ailleurs. Absent ou refusé → l'accueil.
export function lireRetour(parametres: LocationQuery): string {
  const retour = lireTexte(parametres, 'retour')
  return retour.startsWith('/') && !retour.startsWith('//') ? retour : '/'
}

// tag=four,rapide → ['four', 'rapide'] ; absent → []
export function lireListe(parametres: LocationQuery, nom: string): string[] {
  return lireTexte(parametres, nom).split(',').filter(Boolean)
}
