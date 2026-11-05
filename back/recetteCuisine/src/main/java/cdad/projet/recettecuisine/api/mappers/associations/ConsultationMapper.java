package cdad.projet.recettecuisine.api.mappers.associations;

import cdad.projet.recettecuisine.api.dtos.associations.consultation.ConsultationLectureDto;
import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Lecture seule : une consultation se crée par POST /recettes/{id}/vue/ (ConsultationService.enregistrerVue). */
@Mapper(config = DtoMapperConfig.class)
public interface ConsultationMapper {
    @Mapping(target = "personneId", source = "id.cle1")
    @Mapping(target = "recetteId", source = "id.cle2")
    ConsultationLectureDto toDto(Consultation entity);
}
