import type { components } from '~/client-api/types/api'

type Jeton = components['schemas']['TokenDto']
type Connexion = components['schemas']['ConnexionDto']
type User = components['schemas']['PersonneCompteDto']

// Marge avant l'expiration : couvre le trajet de la requête et un léger décalage d'horloge (refresh anticipé côté front).
const MARGE_EXPIRATION_MS = 10_000

// Refresh en cours, partagé : plusieurs 401 en même temps n'en lancent qu'un (le back fait tourner le refresh token).
let refreshEnCours: Promise<boolean> | null = null

// Session de l'utilisateur : jeton d'accès en mémoire, sa date de fin, et son compte.
// Le refresh token reste dans le cookie HttpOnly, géré par le navigateur.
export function useAuth() {
  // ─── Données partagées (une case par bulle) ───
  const jeton = useState<string | null>('auth-jeton', () => null)
  // Fin de validité du jeton, en millisecondes (comparable à Date.now()).
  const expiration = useState<number | null>('auth-expiration', () => null)
  // Compte de la personne du jeton (/auth/me/) ; null si pas connecté.
  const user = useState<User | null>('user-me', () => null)

  const { apiBase } = useRuntimeConfig().public
  // Sans les hooks de $api : un refresh refusé ne relance pas un refresh.
  const appelAuth = $fetch.create({ baseURL: `${apiBase}/auth/` })

  // ─── Interne ───

  // Seul endroit qui écrit la session : jeton, date de fin, puis compte (me).
  // Avec la réponse du login ou du refresh : session ouverte ; avec null : session vidée.
  async function actualiserSessionUtilisateur(reponse: Jeton | null) {
    jeton.value = reponse?.accessToken ?? null
    expiration.value = jeton.value && reponse?.expiresAt ? Date.parse(reponse.expiresAt) : null
    await me()
  }

  // Charge le compte de la personne du jeton, seulement s'il manque ou ne correspond plus au jeton.
  // forcer : recharge quand même (après une modification du profil).
  async function me(forcer = false) {
    // Pas de jeton : pas de compte.
    if (!jeton.value) {
      user.value = null
      return user
    }

    // Id de la personne dans le jeton (champ sub du JWT, pas de pseudo dedans).
    // Lu sans vérifier la signature : seul le back vérifie, ici on compare juste.
    let idJeton: number | null
    try {
      const contenu = (jeton.value.split('.')[1] ?? '').replace(/-/g, '+').replace(/_/g, '/')
      idJeton = Number(JSON.parse(atob(contenu)).sub)
    } catch {
      idJeton = null
    }

    // Compte absent, ou d'une autre personne que celle du jeton : on recharge.
    if (forcer || !user.value || user.value.id !== idJeton) {
      try {
        user.value = await appelAuth<User>('me/', { headers: { Authorization: `Bearer ${jeton.value}` } })
      } catch {
        user.value = null
      }
    }

    return user
  }

  // ─── Utilitaire ───

  // Vrai si le jeton est expiré ou le sera dans moins que la marge ; faux sans date connue (le 401 prend le relais).
  function bientotExpire() {
    return expiration.value !== null && Date.now() > expiration.value - MARGE_EXPIRATION_MS
  }

  // ─── Actions ───

  async function connexion(identifiants: Connexion) {
    await actualiserSessionUtilisateur(await appelAuth<Jeton>('login/', { method: 'POST', body: identifiants }))
  }

  function rafraichir() {
    // Le cookie de refresh n'existe que dans le navigateur.
    if (import.meta.server) return Promise.resolve(false)
    refreshEnCours ??= appelAuth<Jeton>('refresh/', { method: 'POST', body: {} })
      .then(async (reponse) => {
        await actualiserSessionUtilisateur(reponse)
        return jeton.value !== null
      })
      .catch(async () => {
        await actualiserSessionUtilisateur(null)
        return false
      })
      .finally(() => {
        refreshEnCours = null
      })
    return refreshEnCours
  }

  // Recharge le compte même si c'est la même personne : pseudo, image ou version ont pu changer.
  async function rechargerCompte() {
    await me(true)
  }

  async function deconnexion() {
    try {
      await appelAuth('logout/', { method: 'POST', body: {} })
    } finally {
      // Même si le back ne répond pas : on oublie la session côté front.
      await actualiserSessionUtilisateur(null)
    }
  }

  return { jeton: readonly(jeton), me: readonly(user), bientotExpire, connexion, rafraichir, rechargerCompte, deconnexion }
}
