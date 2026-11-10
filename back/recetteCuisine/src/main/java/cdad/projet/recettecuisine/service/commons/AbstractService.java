package cdad.projet.recettecuisine.service.commons;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.commons.BasePersistable;
import cdad.projet.recettecuisine.persistance.commons.CompositeIdentifier;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;
import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;
import cdad.projet.recettecuisine.service.commons.exceptions.ForbiddenException;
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
 * CRUD commun à tous les services, avec les droits d'accès :
 * - lire : le service concret redéfinit findVisible/findAllVisible avec les requêtes de son repository ;
 * - créer, modifier, supprimer : réservé au propriétaire (proprietaire), sinon 403 ; puis requireModifiable (ex. 409).
 * Sans redéfinition, tout le monde lit et modifie tout.
 * Les autres règles métier passent par les hooks prepare… des services concrets.
 * Validation des entités par JPA après les callbacks, pas avant les dates techniques.
 */
public abstract class AbstractService<T extends BasePersistable<PK>, PK extends Serializable, R extends BaseRepository<T, PK>>
        implements Service<T, PK> {
    protected final R repository;
    protected final CurrentPersonne currentPersonne;

    protected AbstractService(R repository, CurrentPersonne currentPersonne) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.currentPersonne = Objects.requireNonNull(currentPersonne, "currentPersonne");
    }

    /** Un élément visible par moi (null = visiteur non connecté). Par défaut : tout est visible. */
    protected Optional<T> findVisible(PK id, Long moi) { return repository.findById(id); }

    /** Les éléments visibles par moi, filtrés par la requête pour garder une pagination juste. Par défaut : tout. */
    protected Page<T> findAllVisible(Long moi, Pageable pageable) { return repository.findAll(pageable); }

    /** Seule personne autorisée à créer, modifier ou supprimer cet élément ; null = pas de règle (tout le monde). */
    protected Long proprietaire(T entity) { return null; }

    /** Refuse toute écriture sur un élément figé (ex. contenu d'une recette notée), après le contrôle du propriétaire. */
    protected void requireModifiable(T entity) { }

    /** Préparation locale (par exemple normalisation/unicité du mail), pas une revalidation du DTO. */
    protected void prepareSave(T entity) { }

    /** Capture l'état utile avant mutation et retourne le contrôle métier à appliquer après celle-ci. */
    protected Consumer<T> prepareUpdate(T current) { return updated -> {}; }

    /** Avant la suppression, après le contrôle du propriétaire (ex. refus 409, nettoyage lié). */
    protected void prepareDelete(T entity) { }

    /** Propre à une création (ex. auteur = moi, doublon en 409), avant le contrôle du propriétaire. */
    protected void prepareCreate(T entity) { }

    @Override
    @Transactional
    public T create(T entity) {
        Objects.requireNonNull(entity, "entity");
        prepareCreate(entity);
        requireEcriture(entity);
        prepareSave(entity);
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
        requireEcriture(entity);
        Consumer<T> validate = prepareUpdate(entity);
        Objects.requireNonNull(changes, "changes").accept(entity);
        requireEcriture(entity); // encore permis après modification (ex. étape déplacée vers la recette d'un autre)
        validate.accept(entity);
        prepareSave(entity);
        return repository.save(entity);
    }

    @Override
    @Transactional
    public T update(T entity) {
        Objects.requireNonNull(entity, "entity");
        requireId(entity.getId());
        T current = getById(entity.getId());
        requireEcriture(current);
        Consumer<T> validate = prepareUpdate(current);
        requireEcriture(entity);
        validate.accept(entity);
        prepareSave(entity);
        return repository.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<T> findById(PK id) {
        requireId(id);
        return findVisible(id, currentPersonne.optionalId());
    }

    @Override
    @Transactional(readOnly = true)
    public T getById(PK id) {
        requireId(id);
        return findById(id).orElseThrow(() -> new NotFoundException("La ressource demandée est introuvable (identifiant : " + id + ")."));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<T> findAll(Pageable pageable) { return findAllVisible(currentPersonne.optionalId(), pageable); }

    @Override
    @Transactional
    public void deleteById(PK id) {
        requireId(id);
        T entity = getById(id);
        requireEcriture(entity);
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

    /** Écriture permise : d'abord le propriétaire (403), puis l'élément modifiable (requireModifiable). */
    private void requireEcriture(T entity) {
        Long proprietaire = proprietaire(entity);
        if (proprietaire != null && !proprietaire.equals(currentPersonne.id())) {
            throw new ForbiddenException("Vous ne pouvez modifier que ce qui vous appartient.");
        }
        requireModifiable(entity);
    }

}
