package cdad.projet.recettecuisine.api.controllers.commons;

import cdad.projet.recettecuisine.api.mappers.commons.EntityDtoMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.service.commons.Service;
import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;

import java.util.Objects;
import java.util.function.Consumer;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.JsonNode;

/** Seulement la plomberie CRUD ; les routes et types DTO restent explicites. */
public abstract class CrudControllerSupport<E, PK, W, P, L> {
    protected final Service<E, PK> service;
    protected final EntityDtoMapper<E, W, P, L> mapper;
    protected final EntityReferences references;
    protected final PatchSupport patches;

    protected CrudControllerSupport(Service<E, PK> service, EntityDtoMapper<E, W, P, L> mapper,
            EntityReferences references, PatchSupport patches) {
        this.service = service;
        this.mapper = mapper;
        this.references = references;
        this.patches = patches;
    }

    protected ResponseEntity<PagedModel<L>> list(Pageable pageable) {
        return ResponseEntity.ok(new PagedModel<>(service.findAll(pageable).map(mapper::toDto)));
    }

    protected ResponseEntity<L> read(PK id) {
        return ResponseEntity.ok(mapper.toDto(service.getById(id)));
    }

    protected ResponseEntity<L> create(W request) {
        E entity = service.createWith(() -> mapper.toEntity(request, references));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toDto(entity));
    }

    protected ResponseEntity<L> replace(PK id, W request) {
        return ResponseEntity.ok(mapper.toDto(service.updateWith(id, replaceChanges(request))));
    }

    protected ResponseEntity<L> modify(PK id, JsonNode request, Class<P> type) {
        return modify(id, patches.prepare(request, type));
    }

    protected ResponseEntity<L> modify(PK id, PatchSupport.Prepared<P> request) {
        return ResponseEntity.ok(mapper.toDto(service.updateWith(id, patchChanges(request))));
    }

    /** PUT : tous les champs éditables du DTO recopiés dans l'entité chargée. */
    protected Consumer<E> replaceChanges(W request) {
        return entity -> mapper.replace(request, entity, references);
    }

    /** PATCH : le DTO courant reçoit les seules propriétés envoyées, puis est recopié dans l'entité chargée. */
    protected Consumer<E> patchChanges(PatchSupport.Prepared<P> request) {
        return entity -> {
            P current = mapper.toModificationDto(entity);
            mapper.patch(patches.apply(request, current), entity, references);
        };
    }

    protected ResponseEntity<Void> remove(PK id) {
        service.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    protected static void requireSameId(Long supplied, Long path) {
        if (!Objects.equals(supplied, path)) {
            throw new BadRequestException("L'identifiant du corps doit correspondre au chemin et ne peut pas être null.");
        }
    }

    protected static CompositeId2Long key(Long first, Long second) {
        var id = new CompositeId2Long();
        id.setCle1(first);
        id.setCle2(second);
        return id;
    }

    /** Vérifie les composantes du corps complet PUT, puis construit la clé du chemin. */
    protected static CompositeId2Long checkedKey(Long first, Long second, Long suppliedFirst, Long suppliedSecond) {
        requireSameId(suppliedFirst, first);
        requireSameId(suppliedSecond, second);
        return key(first, second);
    }
}
