import type { components } from '~/client-api/types/api'
import { useAuth } from '~/client-api/commun/useAuth'
import { crudPersonnes, type PersonneEcriture, type PersonneInscription, type PersonneModification } from '~/client-api/personne/_personne'

// Mon compte : tout ce que l'utilisateur connecté fait sur son profil. Les pages passent par ici, jamais par useAuth.
// useAuth() pris en première ligne de chaque fonction, avant tout await (règle des use…).
export const monCompte = {
  // Mon compte (id, pseudo, mail, image, version), réactif et en lecture seule ; null si pas connecté.
  lire() {
    return useAuth().me
  },

  // Vrai si quelqu'un est connecté, quand on n'a pas besoin de ses données (getter : monCompte.estConnecte).
  // Lu dans un template ou un computed, il reste réactif (le compte qu'il lit est une ref partagée).
  get estConnecte() {
    return useAuth().me.value !== null
  },

  // Connexion avec mail et mot de passe : la session (jeton, compte) est gérée par useAuth.
  async connexion(identifiants: components['schemas']['ConnexionDto']) {
    await useAuth().connexion(identifiants)
  },

  // Déconnexion : session oubliée côté front, même si le back ne répond pas (géré par useAuth).
  async deconnexion() {
    await useAuth().deconnexion()
  },

  // Le back crée le compte sans jeton : on se connecte juste après.
  async inscription(donnees: PersonneInscription) {
    const auth = useAuth()
    await crudPersonnes.post(donnees)
    await auth.connexion({ adresseMail: donnees.adresseMail, motDePasse: donnees.motDePasse })
  },

  // Modification partielle de mon profil (pseudo, image), puis compte rechargé.
  // La version de mon compte est ajoutée d'office : le back refuse (409) si le profil a changé entre-temps.
  async modifier(modif: PersonneModification) {
    const auth = useAuth()
    const compte = auth.me.value
    if (!compte?.id) throw new Error('Pas connecté.')
    const reponse = await crudPersonnes.patch(compte.id, { version: compte.version, ...modif })
    await auth.rechargerCompte()
    return reponse
  },

  // Remplacement complet de mon profil (le mail doit rester le même : 501 sinon), puis compte rechargé.
  async remplacer(profil: PersonneEcriture) {
    const auth = useAuth()
    const compte = auth.me.value
    if (!compte?.id) throw new Error('Pas connecté.')
    const reponse = await crudPersonnes.put(compte.id, { version: compte.version, ...profil })
    await auth.rechargerCompte()
    return reponse
  },

  // Recharge mon compte depuis le back (si un autre système l'a modifié ; facultatif pour ce TP).
  async recharger() {
    await useAuth().rechargerCompte()
  }
}
