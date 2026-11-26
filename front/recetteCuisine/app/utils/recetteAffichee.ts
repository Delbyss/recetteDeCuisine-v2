import type { Recette, RecetteResume } from '~/client-api/recette'
import { images } from '~/client-api/image'

// Ce qu'affiche le détail d'une recette. Même forme pour une recette lue au back (page de la recette) et pour
// la saisie en cours (aperçu du formulaire) : un seul affichage pour les deux.
export interface RecetteAffichee {
  // Absent pour l'aperçu d'une recette pas encore créée (pas de cœur)
  id?: number
  favori?: boolean
  titre: string
  description?: string
  categorie?: Categorie
  image: string
  prive: boolean
  preparationMinutes?: number
  cuissonMinutes?: number
  reposMinutes?: number
  portions?: number
  ingredients: string[]
  // Dans l'ordre
  etapes: string[]
  ustensiles: string[]
  tags: string[]
  conseils?: string
  auteur?: { pseudo: string, image: string }
  datePublication?: string
  // Absente sans avis
  note?: { moyenne: number, nombreAvis: number }
  nombreVues?: number
}

// Ce qu'affiche une carte : le résumé d'une recette, sans catégorie pour l'aperçu d'une recette pas encore classée
export type RecetteCarte = Omit<RecetteResume, 'categorie'> & { categorie?: Categorie }

export function depuisRecetteLue(recette: Recette): RecetteAffichee {
  return {
    id: recette.id,
    favori: recette.favori,
    titre: recette.titre,
    description: recette.description ?? undefined,
    categorie: recette.categorie,
    image: images.urlRecette(recette.imgFichier),
    prive: recette.etat === 'PRIVE',
    preparationMinutes: recette.preparationMinutes,
    cuissonMinutes: recette.cuissonMinutes,
    reposMinutes: recette.reposMinutes,
    portions: recette.portions,
    ingredients: recette.ingredients.map(ingredient => ingredient.texte),
    etapes: [...recette.etapes].sort((a, b) => a.ordre - b.ordre).map(etape => etape.texte),
    ustensiles: recette.ustensiles.map(ustensile => ustensile.texte),
    tags: recette.tags.map(tag => tag.nom),
    conseils: recette.conseils ?? undefined,
    auteur: recette.auteurPseudo ? { pseudo: recette.auteurPseudo, image: images.urlProfil(recette.auteurImgFichier) } : undefined,
    datePublication: recette.datePublication ?? undefined,
    note: recette.nombreAvis && recette.noteMoyenne != null
      ? { moyenne: recette.noteMoyenne, nombreAvis: recette.nombreAvis }
      : undefined,
    nombreVues: recette.nombreVues
  }
}
