package cdad.projet.recettecuisine.api.mappers;

import cdad.projet.recettecuisine.api.mappers.commons.ConditionsPatch;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferenceMapper;

import org.mapstruct.InjectionStrategy;
import org.mapstruct.MapperConfig;
import org.mapstruct.ReportingPolicy;

@MapperConfig(componentModel = "spring", injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        unmappedTargetPolicy = ReportingPolicy.ERROR, uses = {EntityReferenceMapper.class, ConditionsPatch.class})
public interface DtoMapperConfig {
}
