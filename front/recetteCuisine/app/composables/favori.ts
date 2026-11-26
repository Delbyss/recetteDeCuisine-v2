import { favoris } from '~/client-api/favori'

// Cœur des favoris d'une recette (carte, page de la recette) : son état, et le clic qui l'ajoute ou la retire.
// Le cœur change tout de suite, puis le back est appelé ; refusé : il revient et un message prévient.
// Pas connecté : popup de connexion. À appeler en haut du composant (useToast).
export function useFavori(recetteId: () => number | undefined, depart: () => boolean | undefined) {
  const favori = ref(depart() ?? false)
  watch(depart, (valeur) => {
    favori.value = valeur ?? false
  })
  const toast = useToast()

  async function basculer() {
    const id = recetteId()
    if (!id) return
    const avant = favori.value
    favori.value = !avant
    try {
      await (avant ? favoris.retirer(id) : favoris.ajouter(id))
    } catch {
      favori.value = avant
      toast.add({ title: 'Favori non enregistré, réessaie.', color: 'error', icon: 'i-lucide-circle-alert' })
    }
  }

  function cliquer() {
    siConnecte(basculer, () => demanderConnexion('Connecte-toi pour garder cette recette dans tes favoris.'))
  }

  return { favori, cliquer }
}
