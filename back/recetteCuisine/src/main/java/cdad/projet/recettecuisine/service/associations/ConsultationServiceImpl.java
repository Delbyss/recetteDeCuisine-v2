package cdad.projet.recettecuisine.service.associations;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.commons.Horodatage;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.persistance.repositories.associations.ConsultationRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.commons.exceptions.ForbiddenException;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consultations (vues) : privées, chacun ne voit que les siennes ; les autres ne voient que le compteur nombreVues
 * de la recette. Écrites seulement par enregistrerVue ; supprimées avec leur recette (cascade JPA), pas depuis l'API.
 */
@Service
public class ConsultationServiceImpl extends AbstractService<Consultation, CompositeId2Long, ConsultationRepository> implements ConsultationService {
    private final RecetteRepository recettes;

    public ConsultationServiceImpl(ConsultationRepository repository, CurrentPersonne currentPersonne, RecetteRepository recettes) {
        super(repository, currentPersonne);
        this.recettes = recettes;
    }

    @Override
    protected Optional<Consultation> findVisible(CompositeId2Long id, Long moi) {
        return repository.findVisible(id.getCle1(), id.getCle2(), moi);
    }

    @Override
    protected Page<Consultation> findAllVisible(Long moi, Pageable pageable) { return repository.findAllVisible(moi, pageable); }

    /** Appeler plusieurs fois n'est pas une erreur : la première vue crée la ligne, les suivantes changent sa date. */
    @Override
    @Transactional
    public Consultation enregistrerVue(Long recetteId) {
        Long moi = currentPersonne.id();
        var recette = recettes.findVisible(recetteId, moi) // même règle que GET /recettes/{id}/
                .orElseThrow(() -> new NotFoundException("La recette demandée est introuvable."));
        if (recette.getAuteur().getId().equals(moi)) {
            throw new ForbiddenException("Vous ne pouvez pas consulter votre propre recette.");
        }
        repository.enregistrerVue(moi, recetteId, Horodatage.maintenant());
        return getMienne(recetteId);
    }

    @Override
    @Transactional(readOnly = true)
    public Consultation getMienne(Long recetteId) {
        var id = new CompositeId2Long();
        id.setCle1(currentPersonne.id());
        id.setCle2(recetteId);
        return getById(id);
    }
}
