package cdad.projet.recettecuisine.api.mappers.recette;

import cdad.projet.recettecuisine.api.dtos.recette.tag.TagLectureDto;
import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import org.mapstruct.Mapper;

/** Lecture seule : un tag se crée et se supprime par les recettes (RecetteService), jamais par l'API tags. */
@Mapper(config = DtoMapperConfig.class)
public interface TagMapper {
    TagLectureDto toDto(Tag entity);
}
