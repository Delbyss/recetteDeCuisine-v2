package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.service.commons.Service;

public interface ConsultationService extends Service<Consultation, CompositeId2Long> {
    /**
     * La personne connectée voit la recette : crée sa consultation la première fois, sinon met à jour la date de vue
     * (jamais de 409, même pour deux appels simultanés). Recette visible pour moi (sinon 404) et pas la mienne (403).
     * Appelée par POST /recettes/{id}/vue/.
     */
    Consultation enregistrerVue(Long recetteId);

    /** Ma consultation de cette recette (sinon 404). */
    Consultation getMienne(Long recetteId);
}
