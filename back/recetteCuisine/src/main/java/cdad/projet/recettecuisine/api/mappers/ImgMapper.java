package cdad.projet.recettecuisine.api.mappers;

import cdad.projet.recettecuisine.api.mappers.commons.EntityDtoMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;

import cdad.projet.recettecuisine.api.dtos.img.ImgEcritureDto;
import cdad.projet.recettecuisine.api.dtos.img.ImgModificationDto;
import cdad.projet.recettecuisine.api.dtos.img.ImgLectureDto;
import cdad.projet.recettecuisine.persistance.entities.Img;
import org.mapstruct.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Mapper(config = DtoMapperConfig.class)
public interface ImgMapper extends EntityDtoMapper<Img, ImgEcritureDto, ImgModificationDto, ImgLectureDto> {
    @RelationsSortie
    ImgLectureDto toDto(Img entity);

    @RelationsSortie
    ImgModificationDto toModificationDto(Img entity);

    @BeanMapping(ignoreByDefault = true)
    @ChampsEditables
    Img toEntity(ImgEcritureDto dto, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true)
    void replace(ImgEcritureDto dto, @MappingTarget Img entity, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    void patch(ImgModificationDto dto, @MappingTarget Img entity, @Context EntityReferences references);

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "proprietaireId", source = "proprietaire", qualifiedByName = "identifier")
    @interface RelationsSortie {}

    /** Liste blanche partagée, définie une seule fois pour cette ressource. */
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "role", source = "role")
    @Mapping(target = "proprietaire", source = "proprietaireId", qualifiedByName = "reference")
    @interface ChampsEditables {}
}
