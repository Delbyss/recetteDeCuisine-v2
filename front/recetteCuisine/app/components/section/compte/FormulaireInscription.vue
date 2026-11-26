<script setup lang="ts">
import type { AuthFormField, FormSubmitEvent } from '@nuxt/ui'
import { monCompte } from '~/client-api/personne/monCompte'

// Formulaire de création de compte ; fin : compte créé et personne connectée, la page décide où aller.
const emit = defineEmits<{ fin: [] }>()

type Inscription = { pseudo: string, adresseMail: string, motDePasse: string, confirmation: string }

const champs: AuthFormField[] = [
  { name: 'pseudo', type: 'text', label: 'Pseudo', placeholder: 'Lea', required: true },
  { name: 'adresseMail', type: 'email', label: 'Adresse mail', placeholder: 'lea@mijote.test', required: true },
  {
    name: 'motDePasse',
    type: 'password',
    label: 'Mot de passe',
    description: `${MOT_DE_PASSE_MIN} caractères au moins.`,
    required: true
  },
  { name: 'confirmation', type: 'password', label: 'Confirmer le mot de passe', required: true }
]

// Règles vérifiées avant l'envoi ; tant qu'il y a une erreur, rien ne part.
function valider(etat: Partial<Inscription>) {
  return erreursFormulaire({
    pseudo: erreurPseudo(etat.pseudo),
    adresseMail: erreurMail(etat.adresseMail),
    motDePasse: erreurNouveauMotDePasse(etat.motDePasse),
    confirmation: etat.confirmation === etat.motDePasse ? undefined : 'Les deux mots de passe sont différents.'
  })
}

// Erreur du back (pseudo ou mail déjà pris : 409), affichée au-dessus du bouton
const erreur = ref<ErreurAffichee | null>(null)

async function creerCompte(evenement: FormSubmitEvent<Inscription>) {
  erreur.value = null
  // La confirmation reste ici : le back ne reçoit que pseudo, mail et mot de passe
  const { pseudo, adresseMail, motDePasse } = evenement.data
  try {
    await monCompte.inscription({ pseudo, adresseMail, motDePasse })
    emit('fin')
  } catch (e) {
    erreur.value = erreurAffichee(e)
  }
}

// Lien vers l'autre formulaire : la page où revenir (?retour=) suit
const parametres = useParametresUrl()
</script>

<template>
  <UAuthForm
    title="Créer un compte"
    :fields="champs"
    :validate="valider"
    :submit="{ label: 'Créer mon compte' }"
    @submit="creerCompte"
  >
    <template #validation>
      <UiAlerteErreur :erreur="erreur" />
    </template>

    <template #footer>
      Déjà un compte ?
      <ULink
        :to="{ path: '/compte/connexion', query: { retour: lireTexte(parametres, 'retour') || undefined } }"
        class="text-primary font-medium"
      >
        Se connecter
      </ULink>
    </template>
  </UAuthForm>
</template>
