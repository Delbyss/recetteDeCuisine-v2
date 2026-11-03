package cdad.projet.recettecuisine.api.mappers.recette;

import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;

import cdad.projet.recettecuisine.api.mappers.commons.EntityDtoMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;

import cdad.projet.recettecuisine.api.dtos.recette.ustensile.UstensileEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.ustensile.UstensileModificationDto;
import cdad.projet.recettecuisine.api.dtos.recette.ustensile.UstensileLectureDto;
import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import org.mapstruct.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Mapper(config = DtoMapperConfig.class)
public interface UstensileMapper extends EntityDtoMapper<Ustensile, UstensileEcritureDto, UstensileModificationDto, UstensileLectureDto> {
    @RelationsSortie
    UstensileLectureDto toDto(Ustensile entity);

    @RelationsSortie
    UstensileModificationDto toModificationDto(Ustensile entity);

    @BeanMapping(ignoreByDefault = true)
    @ChampsEditables
    Ustensile toEntity(UstensileEcritureDto dto, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true)
    void replace(UstensileEcritureDto dto, @MappingTarget Ustensile entity, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    void patch(UstensileModificationDto dto, @MappingTarget Ustensile entity, @Context EntityReferences references);

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "recetteId", source = "recette", qualifiedByName = "identifier")
    @interface RelationsSortie {}

    /** Liste blanche partagée, définie une seule fois pour cette ressource. */
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "texte", source = "texte")
    @Mapping(target = "recette", source = "recetteId", qualifiedByName = "reference")
    @interface ChampsEditables {}
}
