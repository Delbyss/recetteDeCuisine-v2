package cdad.projet.recettecuisine.api.mappers.commons;

import cdad.projet.recettecuisine.persistance.commons.BasePersistable;
import org.hibernate.proxy.HibernateProxy;
import org.mapstruct.Context;
import org.mapstruct.Named;
import org.mapstruct.TargetType;
import org.springframework.stereotype.Component;

@Component
public class EntityReferenceMapper {
    @Named("reference")
    public <T> T reference(Long id, @TargetType Class<T> type, @Context EntityReferences references) {
        return id == null ? null : references.reference(type, id);
    }

    /** Lit l'ID du proxy sans charger la table référencée. */
    @Named("identifier")
    public Long identifier(BasePersistable<Long> entity) {
        if (entity == null) return null;
        return entity instanceof HibernateProxy proxy
                ? (Long) proxy.getHibernateLazyInitializer().getInternalIdentifier() : entity.getId();
    }
}
