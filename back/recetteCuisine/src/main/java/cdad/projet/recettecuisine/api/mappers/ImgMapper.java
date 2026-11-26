package cdad.projet.recettecuisine.api.mappers;

import cdad.projet.recettecuisine.api.dtos.img.ImgLectureDto;
import cdad.projet.recettecuisine.persistance.entities.Img;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Lecture seule : une image se crée par envoi de fichier (ImgService.envoyer), jamais depuis du JSON. */
@Mapper(config = DtoMapperConfig.class)
public interface ImgMapper {
    @Mapping(target = "proprietaireId", source = "proprietaire", qualifiedByName = "identifier")
    @Mapping(target = "fichier", source = "cleFichier")
    ImgLectureDto toDto(Img entity);
}
