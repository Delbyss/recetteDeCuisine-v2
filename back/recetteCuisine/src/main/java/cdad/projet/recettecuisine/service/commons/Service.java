package cdad.projet.recettecuisine.service.commons;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Contrat CRUD commun des services (lecture filtrée par les droits, écritures contrôlées). */
public interface Service<T, ID> {
    T create(T entity);
    T update(T entity);
    T createWith(Supplier<T> assembler);
    T updateWith(ID id, Consumer<T> changes);
    Optional<T> findById(ID id);
    T getById(ID id);
    Page<T> findAll(Pageable pageable);
    void deleteById(ID id);
    void delete(T entity);
    long count();
    boolean existsById(ID id);
}
