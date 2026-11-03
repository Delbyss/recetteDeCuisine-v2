package cdad.projet.recettecuisine.persistance.commons;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.io.Serializable;
import lombok.ToString;
import org.hibernate.proxy.HibernateProxy;
import org.springframework.data.jpa.domain.AbstractPersistable;

/**
 * Classe mère reprise de Library/Jurassic : ID Spring Data et verrou optimiste.
 * Proposition d'égalité par ID, à rediscuter ; aucune égalité sur la version.
 */
@MappedSuperclass
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public abstract class BaseAbstractPersistable<PK extends Serializable> extends AbstractPersistable<PK>
        implements BasePersistable<PK> {
    @Version
    @Column(name = "version", nullable = false)
    @ToString.Include
    private Long version;

    @Override
    public void setId(PK id) { super.setId(id); }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    private static Class<?> entityClass(Object value) {
        return value instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass() : value.getClass();
    }

    private static Object identifier(BaseAbstractPersistable<?> value) {
        return value instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getInternalIdentifier() : value.getId();
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BaseAbstractPersistable<?> entity)
                || entityClass(this) != entityClass(entity)) return false;
        Object id = identifier(this);
        return id != null && id.equals(identifier(entity));
    }

    /** Hash stable lors de l'attribution de l'ID ; Compromis pas optimisé */
    @Override
    public final int hashCode() { return entityClass(this).hashCode(); }
}
