package cdad.projet.recettecuisine.api.mappers.commons;

/** Résolution explicite des références ; aucune fausse entité fabriquée par MapStruct. */
public interface EntityReferences {
    <T> T reference(Class<T> type, Long id);
}
