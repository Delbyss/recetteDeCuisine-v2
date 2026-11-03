package cdad.projet.recettecuisine.api.mappers.recette;

import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;

import cdad.projet.recettecuisine.api.mappers.commons.EntityDtoMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;

import cdad.projet.recettecuisine.api.dtos.recette.etape.EtapeEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.etape.EtapeModificationDto;
import cdad.projet.recettecuisine.api.dtos.recette.etape.EtapeLectureDto;
import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import org.mapstruct.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Mapper(config = DtoMapperConfig.class)
public interface EtapeMapper extends EntityDtoMapper<Etape, EtapeEcritureDto, EtapeModificationDto, EtapeLectureDto> {
    @RelationsSortie
    EtapeLectureDto toDto(Etape entity);

    @RelationsSortie
    EtapeModificationDto toModificationDto(Etape entity);

    @BeanMapping(ignoreByDefault = true)
    @ChampsEditables
    Etape toEntity(EtapeEcritureDto dto, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true)
    void replace(EtapeEcritureDto dto, @MappingTarget Etape entity, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    void patch(EtapeModificationDto dto, @MappingTarget Etape entity, @Context EntityReferences references);

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "recetteId", source = "recette", qualifiedByName = "identifier")
    @interface RelationsSortie {}

    /** Liste blanche partagée, définie une seule fois pour cette ressource. */
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "ordre", source = "ordre")
    @Mapping(target = "texte", source = "texte")
    @Mapping(target = "recette", source = "recetteId", qualifiedByName = "reference")
    @interface ChampsEditables {}
}
