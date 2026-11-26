import type { RecetteResume } from '~/client-api/recette'

export type Categorie = NonNullable<RecetteResume['categorie']>

// Libellé affiché de chaque catégorie : le back n'envoie que le code
export const LIBELLES_CATEGORIE: Record<Categorie, string> = {
  APERITIF: 'Apéritif',
  ENTREE: 'Entrée',
  PLAT: 'Plat',
  DESSERT: 'Dessert',
  SOUPE: 'Soupe',
  ACCOMPAGNEMENT: 'Accompagnement',
  PETIT_DEJ_BRUNCH: 'Petit-déjeuner et brunch',
  BOISSON: 'Boisson'
}

// Icône de chaque catégorie (formulaire, badge de la recette)
export const ICONES_CATEGORIE: Record<Categorie, string> = {
  APERITIF: 'i-lucide-wine',
  ENTREE: 'i-lucide-salad',
  PLAT: 'i-lucide-cooking-pot',
  DESSERT: 'i-lucide-cake-slice',
  SOUPE: 'i-lucide-soup',
  ACCOMPAGNEMENT: 'i-lucide-carrot',
  PETIT_DEJ_BRUNCH: 'i-lucide-croissant',
  BOISSON: 'i-lucide-cup-soda'
}
