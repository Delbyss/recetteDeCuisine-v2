package cdad.projet.recettecuisine.persistance.commons;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;
import lombok.ToString;
import org.hibernate.proxy.HibernateProxy;

/** Base sans ID généré ; l'entité concrète déclare son @EmbeddedId et ses @MapsId. */
@MappedSuperclass
@ToString(onlyExplicitlyIncluded = true)
public abstract class BaseCompositePersistable<PK extends CompositeIdentifier> implements BasePersistable<PK> {
    @Version
    @Column(name = "version", nullable = false)
    @ToString.Include
    private Long version;

    @Override
    @ToString.Include
    public abstract PK getId();

    @Override
    public abstract void setId(PK id);

    @Override
    public Long getVersion() { return version; }

    @Override
    public void setVersion(Long version) { this.version = version; }

    /** Une clé attribuée ne suffit pas à distinguer une création d'une modification. */
    @Override
    @Transient
    public boolean isNew() { return version == null; }

    private static Class<?> entityClass(Object value) {
        return value instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass() : value.getClass();
    }

    private static CompositeIdentifier identifier(BaseCompositePersistable<?> value) {
        return value instanceof HibernateProxy proxy
                ? (CompositeIdentifier) proxy.getHibernateLazyInitializer().getInternalIdentifier() : value.getId();
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BaseCompositePersistable<?> entity)
                || entityClass(this) != entityClass(entity)) return false;
        CompositeIdentifier id = identifier(this);
        return id != null && id.isComplete() && id.equals(identifier(entity));
    }

    @Override
    public final int hashCode() { return entityClass(this).hashCode(); }
}
