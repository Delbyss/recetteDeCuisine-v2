package cdad.projet.recettecuisine.persistance.commons;

import java.io.Serializable;
import org.springframework.data.domain.Persistable;

/** Contrat commun aux identifiants générés et composés. */
public interface BasePersistable<PK extends Serializable> extends Persistable<PK> {
    void setId(PK id);
    Long getVersion();
    void setVersion(Long version);
}
