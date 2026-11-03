package cdad.projet.recettecuisine.api.mappers.recette;

import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;

import cdad.projet.recettecuisine.api.mappers.commons.EntityDtoMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;

import cdad.projet.recettecuisine.api.dtos.recette.ingredient.IngredientEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.ingredient.IngredientModificationDto;
import cdad.projet.recettecuisine.api.dtos.recette.ingredient.IngredientLectureDto;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import org.mapstruct.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Mapper(config = DtoMapperConfig.class)
public interface IngredientMapper extends EntityDtoMapper<Ingredient, IngredientEcritureDto, IngredientModificationDto, IngredientLectureDto> {
    @RelationsSortie
    IngredientLectureDto toDto(Ingredient entity);

    @RelationsSortie
    IngredientModificationDto toModificationDto(Ingredient entity);

    @BeanMapping(ignoreByDefault = true)
    @ChampsEditables
    Ingredient toEntity(IngredientEcritureDto dto, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true)
    void replace(IngredientEcritureDto dto, @MappingTarget Ingredient entity, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    void patch(IngredientModificationDto dto, @MappingTarget Ingredient entity, @Context EntityReferences references);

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
