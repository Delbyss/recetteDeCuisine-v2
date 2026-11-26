import type { components } from '~/client-api/types/api'
import { factoryClientApiCrud } from '~/client-api/commun/factoryClientApiCrud'
import { useApi } from '~/client-api/commun/useApi'

type S = components['schemas']

export type Image = S['ImgLectureDto']

const { getAll, get, remove } = factoryClientApiCrud<{
  liste: S['PagedModelImgLectureDto']
  detail: Image
  creation: never
  remplacement: never
  modification: never
}>('/images/')

// Envoi d'une image : formulaire multipart, champ « fichier » (le back vérifie type, taille 5 Mo, dimensions).
// Cas particulier, hors factory : le corps n'est pas du JSON.
async function envoyer(fichier: File) {
  const api = useApi()
  const corps = new FormData()
  corps.append('fichier', fichier)
  return await api<Image>('/images/', { method: 'POST', body: corps })
}

// URL du fichier d'une image (pour <img>) par sa clé (imgFichier, auteurImgFichier… des réponses du back),
// ou l'image par défaut donnée si pas d'image. Adresse sans connexion : la clé, impossible à deviner, suffit
// (une balise <img> n'envoie pas le jeton ; c'est ce qui permet d'afficher les images des recettes privées).
function urlFichier(cle: string | null | undefined, parDefaut: string) {
  return cle ? `/api/v1/images/fichiers/${cle}` : parDefaut
}

// Image d'une recette, d'un profil : la leur, sinon l'image par défaut (dossier public/images/)
function urlRecette(cle: string | null | undefined) {
  return urlFichier(cle, '/images/recette-defaut.svg')
}

function urlProfil(cle: string | null | undefined) {
  return urlFichier(cle, '/images/profil-defaut.svg')
}

// /images/ : galerie (mes images + images par défaut), détail, envoi, suppression.
export const images = { getAll, get, remove, envoyer, urlFichier, urlRecette, urlProfil }
