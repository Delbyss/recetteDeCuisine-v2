package cdad.projet.recettecuisine.api.mappers.commons;

import org.mapstruct.Context;
import org.mapstruct.MappingTarget;

/**
 * Contrats indépendants ; PUT copie tous les champs éditables (null compris), PATCH seulement les champs envoyés.
 * @param <E> entité persistée
 * @param <W> DTO d'écriture complète
 * @param <P> DTO de modification partielle
 * @param <L> DTO de lecture retourné par l'API
 */
public interface EntityDtoMapper<E, W, P, L> {
    L toDto(E entity);
    E toEntity(W request, @Context EntityReferences references);
    void replace(W request, @MappingTarget E entity, @Context EntityReferences references);
    /** Ne recopie que les champs envoyés (DTO SuiviPresenceChamps + ConditionsPatch) ; un null envoyé efface. */
    void patch(P request, @MappingTarget E entity, @Context EntityReferences references);
}
