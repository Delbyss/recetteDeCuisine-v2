package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.service.commons.Service;

public interface ConsultationService extends Service<Consultation, CompositeId2Long> {
    /**
     * La personne connectée voit la recette : crée sa consultation la première fois, sinon met à jour la date de vue.
     * Mêmes règles que le POST (recette publique d'un autre). Au contrôleur de décider quand l'appeler.
     */
    Consultation enregistrerVue(Long recetteId);
}
