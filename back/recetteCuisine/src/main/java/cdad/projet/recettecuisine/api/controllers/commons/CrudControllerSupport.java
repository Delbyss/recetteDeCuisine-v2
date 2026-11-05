package cdad.projet.recettecuisine.api.controllers.commons;

import cdad.projet.recettecuisine.api.dtos.commons.DtoVersionnage;
import cdad.projet.recettecuisine.api.mappers.commons.EntityDtoMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.persistance.commons.BasePersistable;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.service.commons.Service;
import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;
import cdad.projet.recettecuisine.service.commons.exceptions.ConflictException;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Objects;
import java.util.function.Consumer;
import org.springframework.core.GenericTypeResolver;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.JsonNode;

/** Seulement la plomberie CRUD ; les routes et types DTO restent explicites. */
public abstract class CrudControllerSupport<E extends BasePersistable<?>, PK, W extends DtoVersionnage, P extends DtoVersionnage, L> {
    protected final Service<E, PK> service;
    protected final EntityDtoMapper<E, W, P, L> mapper;
    protected final EntityReferences references;
    protected final PatchSupport patches;
    /** Classes réelles de E et L, lues dans la déclaration du contrôleur concret (pour le tri). */
    private final Class<?> entite;
    private final Class<?> lecture;

    protected CrudControllerSupport(Service<E, PK> service, EntityDtoMapper<E, W, P, L> mapper,
            EntityReferences references, PatchSupport patches) {
        this.service = service;
        this.mapper = mapper;
        this.references = references;
        this.patches = patches;
        Class<?>[] types = Objects.requireNonNull(GenericTypeResolver.resolveTypeArguments(getClass(), CrudControllerSupport.class));
        this.entite = types[0];
        this.lecture = types[4];
    }

    protected ResponseEntity<PagedModel<L>> list(Pageable pageable) {
        return ResponseEntity.ok(new PagedModel<>(service.findAll(triable(pageable, lecture)).map(mapper::toDto)));
    }

    /** Tri permis sur les champs du DTO renvoyé par cette route (voir triSurDto). */
    protected Pageable triable(Pageable pageable, Class<?> dto) {
        return triSurDto(pageable, dto, entite);
    }

    /**
     * On ne trie que sur ce que le client voit : un champ simple du DTO renvoyé, qui existe aussi dans l'entité
     * (« auteurId » trie sur « auteur.id »). Spring accepte sinon n'importe quel champ de l'entité, même caché
     * (mot de passe, mail) : l'ordre des résultats suffirait à le deviner. Tout autre tri : 400.
     */
    public static Pageable triSurDto(Pageable pageable, Class<?> dto, Class<?> entite) {
        if (pageable.getSort().isUnsorted()) return pageable;
        Sort tri = Sort.by(pageable.getSort().stream()
                .map(ordre -> ordre.withProperty(champTriable(ordre.getProperty(), dto, entite))).toList());
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), tri);
    }

    private static String champTriable(String nom, Class<?> dto, Class<?> entite) {
        Field champ = champ(dto, nom);
        if (champ != null && !Collection.class.isAssignableFrom(champ.getType())) {
            if (champ(entite, nom) != null) return nom;
            String relation = nom.endsWith("Id") ? nom.substring(0, nom.length() - 2) : null;
            if (relation != null && champ(entite, relation) != null) return relation + ".id";
        }
        throw new BadRequestException("Tri impossible sur « " + nom + " » : seuls les champs simples de la réponse sont triables.");
    }

    /** Le champ d'instance de ce nom, dans la classe ou ses parents ; null s'il n'existe pas. */
    private static Field champ(Class<?> type, String nom) {
        for (Class<?> classe = type; classe != null && classe != Object.class; classe = classe.getSuperclass()) {
            for (Field champ : classe.getDeclaredFields()) {
                if (champ.getName().equals(nom) && !Modifier.isStatic(champ.getModifiers())) return champ;
            }
        }
        return null;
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
        return entity -> {
            requireVersion(request.getVersion(), entity);
            mapper.replace(request, entity, references);
        };
    }

    /** PATCH : le DTO courant reçoit les seules propriétés envoyées, puis est recopié dans l'entité chargée. */
    protected Consumer<E> patchChanges(PatchSupport.Prepared<P> request) {
        return entity -> {
            requireVersion(request.values().getVersion(), entity);
            P current = mapper.toModificationDto(entity);
            mapper.patch(patches.apply(request, current), entity, references);
        };
    }

    /** Version envoyée par le front différente de celle en base : quelqu'un a modifié la ressource depuis sa lecture. */
    private static void requireVersion(Long envoyee, BasePersistable<?> entity) {
        if (envoyee != null && !envoyee.equals(entity.getVersion())) {
            throw new ConflictException("Cette ressource a changé. Actualisez-la avant de réessayer.");
        }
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
