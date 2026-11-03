package cdad.projet.recettecuisine.api.mappers.associations;

import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;

import cdad.projet.recettecuisine.api.mappers.commons.EntityDtoMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;

import cdad.projet.recettecuisine.api.dtos.associations.consultation.ConsultationEcritureDto;
import cdad.projet.recettecuisine.api.dtos.associations.consultation.ConsultationModificationDto;
import cdad.projet.recettecuisine.api.dtos.associations.consultation.ConsultationLectureDto;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import org.mapstruct.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Mapper(config = DtoMapperConfig.class)
public interface ConsultationMapper extends EntityDtoMapper<Consultation, ConsultationEcritureDto, ConsultationModificationDto, ConsultationLectureDto> {
    @RelationsSortie
    ConsultationLectureDto toDto(Consultation entity);

    @RelationsSortie
    ConsultationModificationDto toModificationDto(Consultation entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id.cle1", source = "personneId")
    @Mapping(target = "id.cle2", source = "recetteId")
    @Mapping(target = "personne", source = "personneId", qualifiedByName = "reference")
    @Mapping(target = "recette", source = "recetteId", qualifiedByName = "reference")
    @ChampsEditables
    Consultation toEntity(ConsultationEcritureDto dto, @Context EntityReferences references);

    @BeanMapping(ignoreByDefault = true)
    @ChampsEditables
    void replace(ConsultationEcritureDto dto, @MappingTarget Consultation entity, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.SET_TO_NULL)
    void patch(ConsultationModificationDto dto, @MappingTarget Consultation entity, @Context EntityReferences references);

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "personneId", source = "id.cle1")
    @Mapping(target = "recetteId", source = "id.cle2")
    @interface RelationsSortie {}

    /** L'identité du lien n'est pas modifiable. */
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "favori", source = "favori")
    @interface ChampsEditables {}
}
