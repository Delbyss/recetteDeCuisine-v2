// Noms du fil d'Ariane qu'une page ne connaît qu'après chargement, par chemin : '/recette/12' → 'Tarte tatin'.
// La page les donne avec nommerDansFilAriane ; LayoutFilAriane les lit (une page fixe a son breadcrumb, dans definePageMeta).

export function nomsFilAriane() {
  return useState<Record<string, string>>('fil-ariane', () => ({}))
}

// À appeler en haut de la page : le nom suit la donnée (affiché dès qu'elle est chargée)
export function nommerDansFilAriane(chemin: () => string, nom: () => string | undefined) {
  const noms = nomsFilAriane()
  watchEffect(() => {
    const valeur = nom()
    if (valeur) noms.value[chemin()] = valeur
  })
}
