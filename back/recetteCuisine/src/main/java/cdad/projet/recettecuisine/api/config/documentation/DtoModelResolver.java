package cdad.projet.recettecuisine.api.config.documentation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.Annotated;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverterContext;
import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Constraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.TreeSet;

/** Génération des schémas DTO : nullabilité et défaut required indépendant des contraintes. */
public class DtoModelResolver extends ModelResolver {
    public DtoModelResolver(ObjectMapper mapper, boolean openapi31) {
        super(mapper);
        openapi31(openapi31);
    }

    /** Déduit null séparément de required, avec priorité aux indications Swagger explicites. */
    @Override
    protected Boolean resolveNullable(Annotated element, Annotation[] annotations, Schema schema) {
        Boolean explicit = super.resolveNullable(element, annotations, schema);
        if (explicit != null) return explicit;
        if (element != null && element.getRawType().isPrimitive()) return false;
        return !forbidsNull(annotations, new HashSet<>());
    }

    /**
     * Applique uniquement le défaut required des classes marquées @GlobalSchema.
     * Les propriétés sont celles vues par Jackson : héritage, getters et noms JSON inclus.
     * Les types, contraintes et autres informations du schéma restent inchangés.
     */
    @Override
    public io.swagger.v3.oas.models.media.Schema resolve(
            AnnotatedType type, ModelConverterContext context, Iterator<ModelConverter> chain) {
        var resolved = super.resolve(type, context, chain);
        if (resolved == null || type.getType() == null) return resolved;
        var javaType = _mapper.constructType(type.getType());
        var global = javaType.getRawClass().getAnnotation(GlobalSchema.class);
        if (global == null || global.requiredMode() == Schema.RequiredMode.AUTO) return resolved;

        var model = resolved;
        if (model.get$ref() != null && model.get$ref().startsWith("#/components/schemas/")) {
            model = context.getDefinedModels().get(model.get$ref().substring("#/components/schemas/".length()));
        }
        if (model == null || model.getProperties() == null) return resolved;

        Set<String> required = new TreeSet<>();
        if (model.getRequired() != null) required.addAll(model.getRequired());
        for (var property : _mapper.getSerializationConfig().introspect(javaType).findProperties()) {
            if (!model.getProperties().containsKey(property.getName())) continue;
            var member = property.getPrimaryMember();
            var local = member == null ? null : member.getAnnotation(Schema.class);
            var mode = local != null && local.requiredMode() != Schema.RequiredMode.AUTO
                    ? local.requiredMode() : global.requiredMode();
            if (mode == Schema.RequiredMode.REQUIRED) required.add(property.getName());
            else required.remove(property.getName());
        }
        model.setRequired(required.isEmpty() ? null : new ArrayList<>(required));
        return resolved;
    }

    /** Descend dans les contraintes composées standards ; les types visités évitent les cycles. */
    private static boolean forbidsNull(Annotation[] annotations, Set<Class<? extends Annotation>> visited) {
        if (annotations == null) return false;
        for (Annotation annotation : annotations) {
            Class<? extends Annotation> type = annotation.annotationType();
            if (!visited.add(type)) continue;
            if (type == NotNull.class || type == NotBlank.class || type == NotEmpty.class) return true;
            if (type.isAnnotationPresent(Constraint.class) && forbidsNull(type.getAnnotations(), visited)) return true;
        }
        return false;
    }
}
