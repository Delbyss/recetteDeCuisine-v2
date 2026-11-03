package cdad.projet.recettecuisine.api.mappers.recette;

import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;

import cdad.projet.recettecuisine.api.mappers.commons.EntityDtoMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;

import cdad.projet.recettecuisine.api.dtos.recette.tag.TagEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.tag.TagModificationDto;
import cdad.projet.recettecuisine.api.dtos.recette.tag.TagLectureDto;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import org.mapstruct.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Mapper(config = DtoMapperConfig.class)
public interface TagMapper extends EntityDtoMapper<Tag, TagEcritureDto, TagModificationDto, TagLectureDto> {
    TagLectureDto toDto(Tag entity);

    TagModificationDto toModificationDto(Tag entity);

    @BeanMapping(ignoreByDefault = true)
    @ChampsEditables
    Tag toEntity(TagEcritureDto dto, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true)
    void replace(TagEcritureDto dto, @MappingTarget Tag entity, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    void patch(TagModificationDto dto, @MappingTarget Tag entity, @Context EntityReferences references);

    /** Liste blanche partagée, définie une seule fois pour cette ressource. */
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "nom", source = "nom")
    @interface ChampsEditables {}
}
