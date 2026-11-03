package cdad.projet.recettecuisine.service.commons;

import cdad.projet.recettecuisine.persistance.commons.BasePersistable;
import cdad.projet.recettecuisine.persistance.commons.CompositeIdentifier;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;
import cdad.projet.recettecuisine.service.ResourcePermissions;
import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;

import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Structure des archives : interface, classe mère, repository injecté au constructeur.
 * Les règles métier sont ajoutées par les services concrets ; pas de catch global.
 * Validation des entités par JPA après les callbacks, pas avant les dates techniques.
 */
public abstract class AbstractService<T extends BasePersistable<PK>, PK extends Serializable, R extends BaseRepository<T, PK>>
        implements Service<T, PK> {
    protected final R repository;
    protected final ResourcePermissions permissions;

    protected AbstractService(R repository, ResourcePermissions permissions) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
    }

    /** Préparation locale (par exemple normalisation/unicité du mail), pas une revalidation du DTO. */
    protected void prepareSave(T entity) { }

    /** Capture l'état utile avant mutation et retourne le contrôle métier à appliquer après celle-ci. */
    protected Consumer<T> prepareUpdate(T current) { return updated -> {}; }

    protected void prepareDelete(T entity) { }

    /** Contrôles propres à un POST strict, après préparation métier et avant insertion. */
    protected void prepareCreate(T entity) { }

    @Override
    @Transactional
    public T create(T entity) {
        Objects.requireNonNull(entity, "entity");
        permissions.checkCreate(entity);
        prepareSave(entity);
        prepareCreate(entity);
        return repository.save(entity);
    }

    /** L'assemblage des références JPA se fait dans la même transaction que la création. */
    @Override
    @Transactional
    public T createWith(Supplier<T> assembler) {
        return create(Objects.requireNonNull(assembler, "assembler").get());
    }

    /** Modifie l'instance chargée, sans remplacer ID, version ou champs techniques. */
    @Override
    @Transactional
    public T updateWith(PK id, Consumer<T> changes) {
        requireId(id);
        T entity = getById(id);
        permissions.checkWrite(entity);
        Consumer<T> validate = prepareUpdate(entity);
        Objects.requireNonNull(changes, "changes").accept(entity);
        validate.accept(entity);
        permissions.checkWrite(entity);
        permissions.checkReferences(entity);
        prepareSave(entity);
        return repository.save(entity);
    }

    @Override
    @Transactional
    public T update(T entity) {
        Objects.requireNonNull(entity, "entity");
        requireId(entity.getId());
        T current = getById(entity.getId());
        permissions.checkWrite(current);
        Consumer<T> validate = prepareUpdate(current);
        permissions.checkWrite(entity);
        validate.accept(entity);
        permissions.checkReferences(entity);
        prepareSave(entity);
        return repository.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<T> findById(PK id) {
        requireId(id);
        return repository.findById(id).map(entity -> { permissions.checkRead(entity); return entity; });
    }

    @Override
    @Transactional(readOnly = true)
    public T getById(PK id) {
        requireId(id);
        return findById(id).orElseThrow(() -> new NotFoundException("La ressource demandée est introuvable (identifiant : " + id + ")."));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<T> findAll(Pageable pageable) { return repository.findAll(pageable); }

    @Override
    @Transactional
    public void deleteById(PK id) {
        requireId(id);
        T entity = repository.findById(id).orElseThrow(() -> new NotFoundException("La ressource demandée est introuvable (identifiant : " + id + ")."));
        permissions.checkWrite(entity);
        prepareDelete(entity);
        repository.delete(entity);
    }

    @Override
    @Transactional
    public void delete(T entity) {
        if (entity == null || entity.getId() == null) throw new BadRequestException("La ressource et son identifiant sont obligatoires pour la suppression.");
        deleteById(entity.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public long count() { return repository.count(); }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(PK id) {
        requireId(id);
        return repository.existsById(id);
    }

    private void requireId(PK id) {
        if (id == null || id instanceof CompositeIdentifier composite && !composite.isComplete()) {
            throw new BadRequestException("L'identifiant complet est obligatoire.");
        }
    }

}
