package cdad.projet.recettecuisine.api.controllers.commons;

import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.json.JsonMapper;

/** Validation des seules propriétés PATCH présentes, avant tout accès au service. */
@Component
public class PatchSupport {
    private final JsonMapper json;
    private final Validator validator;

    public PatchSupport(JsonMapper json, Validator validator) {
        this.json = json;
        this.validator = validator;
    }

    public <P> Prepared<P> prepare(JsonNode body, Class<P> type) {
        if (body == null || !body.isObject()) {
            throw new BadRequestException("Le corps PATCH doit être un objet JSON.");
        }
        P values;
        try {
            values = json.readerFor(type).readValue(body);
        } catch (MismatchedInputException error) {
            throw new BadRequestException("Une propriété du corps PATCH possède un type ou une valeur JSON invalide.", error);
        }

        var introspector = json.readerFor(type).getConfig().classIntrospectorInstance();
        var javaType = json.constructType(type);
        var description = introspector.introspectForDeserialization(javaType, introspector.introspectClassAnnotations(javaType));
        Set<String> present = new LinkedHashSet<>();
        Set<ConstraintViolation<P>> violations = new LinkedHashSet<>();
        for (var property : description.findProperties()) {
            // READ_ONLY et @JsonIgnore n'ont pas de mutateur désérialisable.
            if (property.couldDeserialize() && (body.has(property.getName())
                    || property.findAliases().stream().anyMatch(alias -> body.has(alias.getSimpleName())))) {
                String name = property.getInternalName();
                present.add(name);
            }
        }
        // Valide le payload partiel, y compris @Valid dans les tableaux, jamais l'entité assemblée.
        // Les violations des propriétés absentes sont exclues avant tout chargement de ressource.
        for (var violation : validator.validate(values)) {
            var path = violation.getPropertyPath().iterator();
            if (path.hasNext() && present.contains(path.next().getName())) violations.add(violation);
        }
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
        return new Prepared<>(body, values, Set.copyOf(present));
    }

    /** Le DTO cible est déjà initialisé depuis l'entité : les absents restent inchangés. */
    public <P> P apply(Prepared<P> patch, P current) {
        return json.readerForUpdating(current).readValue(patch.body());
    }

    public record Prepared<P>(JsonNode body, P values, Set<String> properties) {
        public boolean has(String property) { return properties.contains(property); }
    }
}
