import type { LocationQuery } from 'vue-router'

// Filtres de la liste des recettes, rangés dans l'URL comme la recherche (?categorie=PLAT&dateMin=2025-01-01…).
// Chaque filtre occupe ses paramètres : il est en place dès que l'un d'eux est rempli, et une seule fois.
// Ses choix sont tout prêts (catégories, périodes) : un clic suffit.

export type CleFiltre = 'categorie' | 'date' | 'popularite'

// Un choix du menu : les valeurs qu'il met dans l'URL (paramètre absent = vidé)
export interface ChoixFiltre {
  label: string
  valeurs: Record<string, string>
}

export interface FiltreRecette {
  cle: CleFiltre
  label: string
  icon: string
  // Paramètres d'URL qu'il occupe
  parametres: string[]
  choix: ChoixFiltre[]
}

// Les filtres et leurs choix. Fonction : les périodes se calculent à partir d'aujourd'hui.
export function filtresRecette(): FiltreRecette[] {
  return [
    {
      cle: 'categorie',
      label: 'Catégorie',
      icon: 'i-lucide-tag',
      parametres: ['categorie'],
      choix: Object.entries(LIBELLES_CATEGORIE).map(([code, label]) => ({ label, valeurs: { categorie: code } }))
    },
    {
      cle: 'date',
      label: 'Publication',
      icon: 'i-lucide-calendar',
      parametres: ['dateMin', 'dateMax'],
      choix: periodes(new Date())
    },
    {
      cle: 'popularite',
      label: 'Popularité',
      icon: 'i-lucide-flame',
      parametres: ['tri'],
      choix: [{ label: 'Les plus populaires d\'abord', valeurs: { tri: 'popularite' } }]
    }
  ]
}

export function filtreActif(parametres: LocationQuery, filtre: FiltreRecette) {
  return filtre.parametres.some(parametre => lireTexte(parametres, parametre) !== '')
}

// Choix en place : chaque paramètre du filtre a dans l'URL la valeur du choix
export function estChoisi(parametres: LocationQuery, filtre: FiltreRecette, choix: ChoixFiltre) {
  return filtre.parametres.every(parametre => lireTexte(parametres, parametre) === (choix.valeurs[parametre] ?? ''))
}

// Changements d'URL pour poser un choix (ou retirer le filtre) : tous ses paramètres sont réécrits
export function changementsFiltre(filtre: FiltreRecette, choix?: ChoixFiltre) {
  return Object.fromEntries(filtre.parametres.map(parametre => [parametre, choix?.valeurs[parametre]]))
}

// Valeur d'un filtre en place, en clair : le nom du choix, sinon (URL écrite à la main) les valeurs
export function valeurFiltre(parametres: LocationQuery, filtre: FiltreRecette) {
  const choix = filtre.choix.find(choix => estChoisi(parametres, filtre, choix))
  if (choix) return choix.label
  if (filtre.cle === 'date') return periode(lireTexte(parametres, 'dateMin'), lireTexte(parametres, 'dateMax'))
  return filtre.parametres.map(parametre => lireTexte(parametres, parametre)).join(' ')
}

// Paramètres de l'URL → query de la liste au back (paramètre vide = absent)
export function queryFiltresRecette(parametres: LocationQuery) {
  const valeur = (parametre: string) => lireTexte(parametres, parametre) || undefined
  return {
    recherche: valeur('recherche'),
    tag: valeur('tag'),
    categorie: valeur('categorie'),
    dateMin: valeur('dateMin'),
    dateMax: valeur('dateMax'),
    // Deuxième tri par date : à popularité égale, l'ordre reste le même d'une page à l'autre
    sort: valeur('tri') === 'popularite' ? ['popularite,desc', 'datePublication,desc'] : 'datePublication,desc'
  }
}

// Périodes proposées : les derniers mois, puis l'année en cours et les 3 précédentes
function periodes(aujourdhui: Date): ChoixFiltre[] {
  const annee = aujourdhui.getFullYear()
  const ilYa = (mois: number) => isoLocal(new Date(annee, aujourdhui.getMonth() - mois, aujourdhui.getDate()))
  return [
    { label: 'Moins d\'un mois', valeurs: { dateMin: ilYa(1) } },
    { label: 'Moins de 6 mois', valeurs: { dateMin: ilYa(6) } },
    { label: `Cette année (${annee})`, valeurs: { dateMin: `${annee}-01-01` } },
    ...[1, 2, 3].map(recul => ({
      label: String(annee - recul),
      valeurs: { dateMin: `${annee - recul}-01-01`, dateMax: `${annee - recul}-12-31` }
    }))
  ]
}

function periode(debut: string, fin: string) {
  if (debut && fin) return `du ${dateFr(debut)} au ${dateFr(fin)}`
  return debut ? `depuis le ${dateFr(debut)}` : `jusqu'au ${dateFr(fin)}`
}

// Jour local → 2025-01-31 (toISOString passerait en heure UTC : la veille le soir)
function isoLocal(jour: Date) {
  const deuxChiffres = (nombre: number) => String(nombre).padStart(2, '0')
  return `${jour.getFullYear()}-${deuxChiffres(jour.getMonth() + 1)}-${deuxChiffres(jour.getDate())}`
}

// 2025-01-31 → 31/01/2025 (sans passer par Date : pas de décalage de fuseau)
function dateFr(iso: string) {
  return iso.split('-').reverse().join('/')
}
