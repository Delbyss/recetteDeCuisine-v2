package cdad.projet.recettecuisine.api.mappers;

import cdad.projet.recettecuisine.api.mappers.commons.EntityDtoMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;

import cdad.projet.recettecuisine.api.dtos.personne.PersonneEcritureDto;
import cdad.projet.recettecuisine.api.dtos.personne.PersonneModificationDto;
import cdad.projet.recettecuisine.api.dtos.personne.PersonneLectureDto;
import cdad.projet.recettecuisine.api.dtos.personne.PersonneCompteDto;
import cdad.projet.recettecuisine.api.dtos.personne.PersonneInscriptionDto;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import org.mapstruct.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Mapper(config = DtoMapperConfig.class)
public interface PersonneMapper extends EntityDtoMapper<Personne, PersonneEcritureDto, PersonneModificationDto, PersonneLectureDto> {
    @RelationsSortie
    PersonneLectureDto toDto(Personne entity);

    @RelationsSortie
    PersonneCompteDto toCompteDto(Personne entity);

    /** Copie les champs publics ; le service d’inscription définit le hachage séparément. */
    @BeanMapping(ignoreByDefault = true)
    @ChampsEditables
    Personne toEntity(PersonneEcritureDto dto, @Context EntityReferences references);

    @BeanMapping(ignoreByDefault = true)
    @ChampsEditables
    Personne toEntity(PersonneInscriptionDto dto, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true)
    void replace(PersonneEcritureDto dto, @MappingTarget Personne entity, @Context EntityReferences references);

    /**
     * Seuls les champs envoyés sont recopiés (ConditionsPatch) ; un null envoyé efface.
     * IGNORE : un champ non envoyé ne touche pas l'entité (SET_TO_NULL l'effacerait).
     */
    @ChampsEditables
    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void patch(PersonneModificationDto dto, @MappingTarget Personne entity, @Context EntityReferences references);

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "imgId", source = "img", qualifiedByName = "identifier")
    @Mapping(target = "imgFichier", source = "img.cleFichier")
    @interface RelationsSortie {}

    /** Liste blanche partagée, définie une seule fois pour cette ressource. */
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "pseudo", source = "pseudo")
    @Mapping(target = "adresseMail", source = "adresseMail")
    @Mapping(target = "img", source = "imgId", qualifiedByName = "reference")
    @interface ChampsEditables {}
}
