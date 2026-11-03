package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.api.dtos.personne.PersonneInscriptionDto;
import cdad.projet.recettecuisine.persistance.entities.Personne;

/** Création d'un compte avec mot de passe haché. */
public interface InscriptionService {
    Personne inscrire(PersonneInscriptionDto request);
}
