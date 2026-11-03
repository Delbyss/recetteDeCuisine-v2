package cdad.projet.recettecuisine.api.mappers.commons;

import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import org.springframework.stereotype.Component;

/** Vérifie l'existence sans charger l'entité, puis fournit un proxy dans la transaction du service.
 * Les autorisations restent à vérifier par le métier ; une suppression concurrente reste possible.
 */
@Component
public class JpaEntityReferences implements EntityReferences {
    private final EntityManager entityManager;

    public JpaEntityReferences(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /**
     * Vérifie l'ID par une requête d'existence avant de créer la référence JPA.
     *
     * @param type classe de l'entité référencée
     * @param id identifiant reçu ; null signifie qu'aucune référence n'est demandée
     * @return proxy de l'entité existante, ou null si l'ID est null
     * @throws BadRequestException si l'ID n'est pas strictement positif
     * @throws NotFoundException si aucune entité ne correspond à l'ID
     */
    @Override
    public <T> T reference(Class<T> type, Long id) {
        if (id == null) return null;
        if (id <= 0) throw new BadRequestException("L'identifiant de référence doit être positif.");
        // Nom issu du métamodèle JPA, jamais du contenu d'une requête HTTP.
        String entityName = entityManager.getMetamodel().entity(type).getName();
        boolean exists = !entityManager.createQuery("select 1 from " + entityName + " e where e.id = :id", Integer.class)
                // Une référence est résolue pendant le mapping : ne pas flusher un état partiel avant les contrôles du service.
                .setFlushMode(FlushModeType.COMMIT)
                .setParameter("id", id).setMaxResults(1).getResultList().isEmpty();
        if (!exists) throw new NotFoundException("La référence " + entityName + " d'identifiant " + id + " est introuvable.");
        return entityManager.getReference(type, id);
    }
}
