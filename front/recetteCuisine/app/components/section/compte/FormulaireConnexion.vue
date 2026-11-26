<script setup lang="ts">
import type { AuthFormField, FormSubmitEvent } from '@nuxt/ui'
import { monCompte } from '~/client-api/personne/monCompte'

// Formulaire de connexion (mail, mot de passe) ; fin : connecté, la page décide où aller.
const emit = defineEmits<{ fin: [] }>()

type Identifiants = { adresseMail: string, motDePasse: string }

// Champs : UAuthForm affiche les libellés, les erreurs sous chaque champ et le bouton tout seul.
const champs: AuthFormField[] = [
  { name: 'adresseMail', type: 'email', label: 'Adresse mail', placeholder: 'lea@mijote.test', required: true },
  { name: 'motDePasse', type: 'password', label: 'Mot de passe', required: true }
]

// Règles vérifiées avant l'envoi (les mêmes que le back : ConnexionDto) ; tant qu'il y a une erreur, rien ne part.
function valider(etat: Partial<Identifiants>) {
  return erreursFormulaire({
    adresseMail: erreurMail(etat.adresseMail),
    motDePasse: etat.motDePasse ? undefined : 'Mot de passe obligatoire.'
  })
}

// Erreur renvoyée par le back, affichée au-dessus du bouton.
// 401 : message propre à la connexion (celui du back est commun à toutes les routes).
const erreur = ref<ErreurAffichee | null>(null)

async function seConnecter(evenement: FormSubmitEvent<Identifiants>) {
  erreur.value = null
  try {
    await monCompte.connexion(evenement.data)
    emit('fin')
  } catch (e) {
    erreur.value = erreurAffichee(e, { 401: 'Adresse mail ou mot de passe incorrect.' })
  }
}

// Lien vers l'autre formulaire : la page où revenir (?retour=) suit
const parametres = useParametresUrl()
</script>

<template>
  <UAuthForm
    title="Se connecter"
    :fields="champs"
    :validate="valider"
    :submit="{ label: 'Se connecter' }"
    @submit="seConnecter"
  >
    <template #validation>
      <UiAlerteErreur :erreur="erreur" />
    </template>

    <template #footer>
      <p class="mb-3">
        Pas encore de compte ?
      </p>
      <UButton
        :to="{ path: '/compte/inscription', query: { retour: lireTexte(parametres, 'retour') || undefined } }"
        label="Créer un compte"
        icon="i-lucide-user-plus"
        color="neutral"
        variant="outline"
        block
      />
    </template>
  </UAuthForm>
</template>
