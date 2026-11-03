package cdad.projet.recettecuisine.api.mappers.commons;

import org.mapstruct.Context;
import org.mapstruct.MappingTarget;

/**
 * Contrats indépendants ; PUT et PATCH assemblé copient les nulls éditables.
 * @param <E> entité persistée
 * @param <W> DTO d'écriture complète
 * @param <P> DTO de modification partielle
 * @param <L> DTO de lecture retourné par l'API
 */
public interface EntityDtoMapper<E, W, P, L> {
    L toDto(E entity);
    P toModificationDto(E entity);
    E toEntity(W request, @Context EntityReferences references);
    void replace(W request, @MappingTarget E entity, @Context EntityReferences references);
    /** Reçoit l'état assemblé, jamais un DTO partiel non initialisé. */
    void patch(P request, @MappingTarget E entity, @Context EntityReferences references);
}
