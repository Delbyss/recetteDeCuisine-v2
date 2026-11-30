import type { Recette, RecetteEcriture } from '~/client-api/recette'

// Saisie d'une recette (formulaire de création ou de modification) : son état, ses règles, et ses conversions
// vers l'aperçu, la carte en direct et le corps envoyé au back.

export interface SaisieRecette {
  titre: string
  description: string
  categorie?: Categorie
  // Nouvelle photo choisie sur l'ordinateur (envoyée à l'enregistrement)
  photo: File | null
  // Photo déjà enregistrée (modification) : son id (envoyé au back) et la clé de son fichier (affichage) ;
  // remplacée si une nouvelle photo est choisie
  imgId?: number
  imgFichier?: string
  preparationMinutes?: number
  cuissonMinutes?: number
  reposMinutes?: number
  portions: number
  // Une ligne par élément ; les lignes vides sont ignorées à l'envoi
  ingredients: string[]
  etapes: string[]
  ustensiles: string[]
  tags: string[]
  conseils: string
}

// Limites du back (entités Recette, Ingredient, Etape, Ustensile, Tag) : prévenues avant l'envoi
export const LIMITES_RECETTE = {
  titreMin: 3,
  titreMax: 150,
  descriptionMax: 5000,
  conseilsMax: 3000,
  dureeMax: 10080,
  portionsMax: 1000,
  ingredients: 50,
  etapes: 50,
  ustensiles: 30,
  tags: 10
}

// Ustensiles proposés d'un clic (le champ accepte aussi les autres)
export const SUGGESTIONS_USTENSILES = ['Saladier', 'Fouet', 'Casserole', 'Poêle', 'Cocotte', 'Mixeur', 'Spatule',
  'Planche à découper', 'Rouleau à pâtisserie', 'Moule à tarte', 'Plaque de cuisson', 'Balance de cuisine']

export function saisieVide(): SaisieRecette {
  return {
    titre: '',
    description: '',
    photo: null,
    portions: 4,
    ingredients: [''],
    etapes: [''],
    ustensiles: [],
    tags: [],
    conseils: ''
  }
}

// Saisie de départ pour modifier une recette existante (une ligne vide au moins pour ingrédients et étapes)
export function depuisRecette(recette: Recette): SaisieRecette {
  const ingredients = recette.ingredients.map(ingredient => ingredient.texte)
  const etapes = [...recette.etapes].sort((a, b) => a.ordre - b.ordre).map(etape => etape.texte)
  return {
    titre: recette.titre,
    description: recette.description ?? '',
    categorie: recette.categorie,
    photo: null,
    imgId: recette.imgId,
    imgFichier: recette.imgFichier ?? undefined,
    preparationMinutes: recette.preparationMinutes,
    cuissonMinutes: recette.cuissonMinutes,
    reposMinutes: recette.reposMinutes,
    portions: recette.portions,
    ingredients: ingredients.length ? ingredients : [''],
    etapes: etapes.length ? etapes : [''],
    ustensiles: recette.ustensiles.map(ustensile => ustensile.texte),
    tags: recette.tags.map(tag => tag.nom),
    conseils: recette.conseils ?? ''
  }
}

// Lignes remplies seulement, sans espaces autour
function lignes(textes: string[]) {
  return textes.map(texte => texte.trim()).filter(Boolean)
}

// Nombre de lignes remplies (les lignes vides ou faites d'espaces ne comptent pas)
export function nombreLignes(textes: string[]) {
  return lignes(textes).length
}

// Nom de tag accepté par le back (lettres, chiffres, _) : « Sans gluten » → « Sans_gluten »
export function nomTag(texte: string) {
  return texte.trim().replace(/[\s-]+/g, '_').replace(/[^\p{L}\p{N}_]/gu, '')
}

// Ce qui manque ou dépasse, en phrases ; vide = prête à envoyer
export function erreursSaisie(saisie: SaisieRecette): string[] {
  const L = LIMITES_RECETTE
  const titre = saisie.titre.trim()
  const erreurs: string[] = []
  if (titre.length < L.titreMin) erreurs.push(`Donnez un titre à votre recette (${L.titreMin} caractères au moins).`)
  if (titre.length > L.titreMax) erreurs.push(`Le titre ne doit pas dépasser ${L.titreMax} caractères.`)
  if (!saisie.categorie) erreurs.push('Choisissez une catégorie.')
  if (!saisie.portions || saisie.portions < 1 || saisie.portions > L.portionsMax) {
    erreurs.push(`Indiquez le nombre de portions (1 à ${L.portionsMax}).`)
  }
  const durees = [saisie.preparationMinutes, saisie.cuissonMinutes, saisie.reposMinutes]
  if (durees.some(duree => duree !== undefined && (duree < 0 || duree > L.dureeMax))) {
    erreurs.push(`Une durée doit être comprise entre 0 et ${L.dureeMax} minutes.`)
  }
  if (!lignes(saisie.ingredients).length) erreurs.push('Ajoutez au moins un ingrédient.')
  if (!lignes(saisie.etapes).length) erreurs.push('Décrivez au moins une étape de préparation.')
  if (lignes(saisie.ingredients).length > L.ingredients) erreurs.push(`Pas plus de ${L.ingredients} ingrédients.`)
  if (lignes(saisie.etapes).length > L.etapes) erreurs.push(`Pas plus de ${L.etapes} étapes.`)
  if (saisie.ustensiles.length > L.ustensiles) erreurs.push(`Pas plus de ${L.ustensiles} ustensiles.`)
  if (saisie.tags.length > L.tags) erreurs.push(`Pas plus de ${L.tags} tags.`)
  return erreurs
}

// Avancement, section par section (colonne de droite du formulaire)
export interface EtapeProgression {
  label: string
  faite: boolean
  essentielle: boolean
}

export function progression(saisie: SaisieRecette): EtapeProgression[] {
  return [
    { label: 'Informations générales', faite: saisie.titre.trim().length >= LIMITES_RECETTE.titreMin && !!saisie.categorie, essentielle: true },
    { label: 'Photo', faite: !!saisie.photo || !!saisie.imgId, essentielle: false },
    { label: 'Temps & portions', faite: saisie.portions >= 1, essentielle: true },
    { label: 'Ingrédients', faite: lignes(saisie.ingredients).length > 0, essentielle: true },
    { label: 'Étapes de préparation', faite: lignes(saisie.etapes).length > 0, essentielle: true },
    { label: 'Ustensiles', faite: saisie.ustensiles.length > 0, essentielle: false },
    { label: 'Tags', faite: saisie.tags.length > 0, essentielle: false },
    { label: 'Conseils', faite: !!saisie.conseils.trim(), essentielle: false }
  ]
}

// Aperçu : la saisie telle que la page de la recette l'affichera
export function versRecetteAffichee(saisie: SaisieRecette, image: string, auteur?: RecetteAffichee['auteur']): RecetteAffichee {
  return {
    titre: saisie.titre.trim() || 'Titre de votre recette',
    description: saisie.description.trim() || undefined,
    categorie: saisie.categorie,
    image,
    prive: false,
    preparationMinutes: saisie.preparationMinutes,
    cuissonMinutes: saisie.cuissonMinutes,
    reposMinutes: saisie.reposMinutes,
    portions: saisie.portions,
    ingredients: lignes(saisie.ingredients),
    etapes: lignes(saisie.etapes),
    ustensiles: saisie.ustensiles,
    tags: saisie.tags,
    conseils: saisie.conseils.trim() || undefined,
    auteur
  }
}

// Carte en direct : la saisie sous la forme d'un résumé de recette (comme dans les listes)
export function versCarte(saisie: SaisieRecette, auteur?: { pseudo: string, imgFichier?: string | null }): RecetteCarte {
  return {
    titre: saisie.titre.trim() || 'Titre de votre recette',
    description: saisie.description.trim() || 'Votre description apparaîtra ici.',
    categorie: saisie.categorie,
    etat: 'PUBLIC',
    portions: saisie.portions,
    tags: saisie.tags,
    auteurId: 0,
    auteurPseudo: auteur?.pseudo,
    auteurImgFichier: auteur?.imgFichier,
    nombreAvis: 0,
    noteMoyenne: null
  }
}

// Corps du POST /recettes/ : lignes vides retirées, étapes numérotées dans l'ordre affiché
export function versRecetteEcriture(saisie: SaisieRecette, imgId: number | undefined, etat: RecetteEcriture['etat']): RecetteEcriture {
  return {
    titre: saisie.titre.trim(),
    description: saisie.description.trim() || null,
    categorie: saisie.categorie!,
    etat,
    preparationMinutes: saisie.preparationMinutes,
    cuissonMinutes: saisie.cuissonMinutes,
    reposMinutes: saisie.reposMinutes,
    portions: saisie.portions,
    conseils: saisie.conseils.trim() || null,
    imgId,
    ingredients: lignes(saisie.ingredients).map(texte => ({ texte })),
    etapes: lignes(saisie.etapes).map((texte, i) => ({ ordre: i + 1, texte })),
    ustensiles: lignes(saisie.ustensiles).map(texte => ({ texte })),
    tags: saisie.tags.map(nomTag).filter(Boolean)
  }
}
