package cdad.projet.recettecuisine.api.mappers.associations;

import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;

import cdad.projet.recettecuisine.api.mappers.commons.EntityDtoMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;

import cdad.projet.recettecuisine.api.dtos.associations.recettetag.RecetteTagEcritureDto;
import cdad.projet.recettecuisine.api.dtos.associations.recettetag.RecetteTagModificationDto;
import cdad.projet.recettecuisine.api.dtos.associations.recettetag.RecetteTagLectureDto;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import org.mapstruct.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Mapper(config = DtoMapperConfig.class)
public interface RecetteTagMapper extends EntityDtoMapper<RecetteTag, RecetteTagEcritureDto, RecetteTagModificationDto, RecetteTagLectureDto> {
    @RelationsSortie
    RecetteTagLectureDto toDto(RecetteTag entity);

    @RelationsSortie
    RecetteTagModificationDto toModificationDto(RecetteTag entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id.cle1", source = "recetteId")
    @Mapping(target = "id.cle2", source = "tagId")
    @Mapping(target = "recette", source = "recetteId", qualifiedByName = "reference")
    @Mapping(target = "tag", source = "tagId", qualifiedByName = "reference")
    RecetteTag toEntity(RecetteTagEcritureDto dto, @Context EntityReferences references);

    /** L'identité du lien est celle du chemin, elle n'est jamais remplacée. */
    @BeanMapping(ignoreByDefault = true)
    void replace(RecetteTagEcritureDto dto, @MappingTarget RecetteTag entity, @Context EntityReferences references);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    void patch(RecetteTagModificationDto dto, @MappingTarget RecetteTag entity, @Context EntityReferences references);

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "recetteId", source = "id.cle1")
    @Mapping(target = "tagId", source = "id.cle2")
    @interface RelationsSortie {}
}
