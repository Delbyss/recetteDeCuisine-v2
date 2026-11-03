package cdad.projet.recettecuisine.persistance.repositories.commons;

import cdad.projet.recettecuisine.persistance.commons.BasePersistable;
import java.io.Serializable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

/** Contrat commun repris de la structure Library/Jurassic. */
@NoRepositoryBean
public interface BaseRepository<T extends BasePersistable<PK>, PK extends Serializable>
        extends JpaRepository<T, PK>, JpaSpecificationExecutor<T> {}
