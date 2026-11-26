// Barre de recherche : un texte libre et des tags (#four), affichés à part en étiquettes.
// Un #tag tapé dans le texte en sort une fois fini (suivi d'un espace) et devient une étiquette.

export interface Recherche {
  texte: string
  tags: string[]
}

const EST_TAG = /^#[^#\s]+$/

// « tarte #four mou » → reste « tarte mou », tags [four]. Le mot en cours de frappe (à la fin, sans espace) reste
// dans le texte, même s'il commence par #.
export function extraireTags(saisie: string) {
  const mots = saisie.split(/\s+/).filter(Boolean)
  const fini = /\s$/.test(saisie)
  const enCours = fini ? undefined : mots.pop()
  const tags = mots.filter(mot => EST_TAG.test(mot)).map(mot => mot.slice(1))
  const libres = [...mots.filter(mot => !mot.startsWith('#')), ...(enCours ? [enCours] : [])].join(' ')
  return { reste: libres && fini ? `${libres} ` : libres, tags }
}

// Texte envoyé au back : les mots libres (un #tag encore en cours de frappe n'en fait pas partie)
export function texteLibre(saisie: string) {
  return saisie.split(/\s+/).filter(mot => mot && !mot.startsWith('#')).join(' ')
}

// Ajoute des tags sans doublon (casse ignorée : « Four » et « four » = un seul)
export function ajouterTags(tags: string[], nouveaux: string[]) {
  return nouveaux.reduce((liste, tag) => liste.some(t => memeTag(t, tag)) ? liste : [...liste, tag], tags)
}

export function memeRecherche(a: Recherche, b: Recherche) {
  return a.texte === b.texte && a.tags.length === b.tags.length && a.tags.every((tag, i) => memeTag(tag, b.tags[i] ?? ''))
}

function memeTag(a: string, b: string) {
  return a.toLowerCase() === b.toLowerCase()
}
