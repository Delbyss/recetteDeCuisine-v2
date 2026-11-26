package cdad.projet.recettecuisine.api.mappers.associations;

import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;

import cdad.projet.recettecuisine.api.mappers.commons.EntityDtoMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;

import cdad.projet.recettecuisine.api.dtos.associations.avis.AvisEcritureDto;
import cdad.projet.recettecuisine.api.dtos.associations.avis.AvisModificationDto;
import cdad.projet.recettecuisine.api.dtos.associations.avis.AvisLectureDto;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import org.mapstruct.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Mapper(config = DtoMapperConfig.class)
public interface AvisMapper extends EntityDtoMapper<Avis, AvisEcritureDto, AvisModificationDto, AvisLectureDto> {
    @RelationsSortie
    @Mapping(target = "auteurPseudo", source = "personne.pseudo")
    @Mapping(target = "auteurImgId", source = "personne.img", qualifiedByName = "identifier")
    @Mapping(target = "auteurImgFichier", source = "personne.img.cleFichier")
    AvisLectureDto toDto(Avis entity);

    /** Seulement la note et son texte : AvisService.donner fixe l'auteur (moi) et la recette (chemin). */
    @BeanMapping(ignoreByDefault = true)
    @ChampsEditables
    Avis toEntity(AvisEcritureDto dto, @Context EntityReferences references);

    @BeanMapping(ignoreByDefault = true)
    @ChampsEditables
    void replace(AvisEcritureDto dto, @MappingTarget Avis entity, @Context EntityReferences references);

    /**
     * Seuls les champs envoyés sont recopiés (ConditionsPatch) ; un null envoyé efface.
     * IGNORE : un champ non envoyé ne touche pas l'entité (SET_TO_NULL l'effacerait).
     */
    @ChampsEditables
    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void patch(AvisModificationDto dto, @MappingTarget Avis entity, @Context EntityReferences references);

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "personneId", source = "id.cle1")
    @Mapping(target = "recetteId", source = "id.cle2")
    @interface RelationsSortie {}

    /** L'identité du lien n'est pas modifiable. */
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "etoiles", source = "etoiles")
    @Mapping(target = "texte", source = "texte")
    @interface ChampsEditables {}
}
