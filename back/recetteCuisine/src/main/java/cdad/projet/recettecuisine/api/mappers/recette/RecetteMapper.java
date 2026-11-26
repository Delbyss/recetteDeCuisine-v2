package cdad.projet.recettecuisine.api.mappers.recette;

import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;

import cdad.projet.recettecuisine.api.mappers.commons.EntityDtoMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;

import cdad.projet.recettecuisine.api.dtos.recette.RecetteEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteModificationDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteLectureDto;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import cdad.projet.recettecuisine.api.dtos.recette.EtapeRecetteDto;
import cdad.projet.recettecuisine.api.dtos.recette.IngredientRecetteDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteResumeDto;
import cdad.projet.recettecuisine.api.dtos.recette.UstensileRecetteDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteContenuDto;
import cdad.projet.recettecuisine.api.dtos.recette.tag.TagLectureDto;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.service.recette.RecetteService;
import org.mapstruct.*;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;

@Mapper(config = DtoMapperConfig.class)
public interface RecetteMapper extends EntityDtoMapper<Recette, RecetteEcritureDto, RecetteModificationDto, RecetteLectureDto> {
    @RelationsSortie
    @Mapping(target = "favori", ignore = true) // dépend de la personne connectée : rempli par le contrôleur
    RecetteLectureDto toDto(Recette entity);

    @RelationsSortie
    @Mapping(target = "favori", ignore = true) // dépend de la personne connectée : rempli par le contrôleur
    RecetteResumeDto toResumeDto(Recette entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "texte", source = "texte")
    IngredientRecetteDto toIngredientDto(Ingredient entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "ordre", source = "ordre")
    @Mapping(target = "texte", source = "texte")
    EtapeRecetteDto toEtapeDto(Etape entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    @Mapping(target = "texte", source = "texte")
    UstensileRecetteDto toUstensileDto(Ustensile entity);

    /** Le tag lié, vu depuis la recette. */
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "tag.id")
    @Mapping(target = "version", source = "tag.version")
    @Mapping(target = "nom", source = "tag.nom")
    @Mapping(target = "nombreRecettesPubliques", source = "tag.nombreRecettesPubliques")
    TagLectureDto toTagDto(RecetteTag lien);

    /** Le nom du tag lié (liste de recettes : les noms suffisent). */
    default String toNomTag(RecetteTag lien) {
        return lien.getTag().getNom();
    }

    /** Listes envoyées → nouveaux éléments (id envoyé ignoré : la liste remplace l'ancienne) ; null reste null. */
    default RecetteService.Contenu toContenu(RecetteContenuDto dto) {
        return new RecetteService.Contenu(toIngredients(dto.getIngredients()), toEtapes(dto.getEtapes()),
                toUstensiles(dto.getUstensiles()), dto.getTags());
    }

    List<Ingredient> toIngredients(List<IngredientRecetteDto> dtos);

    List<Etape> toEtapes(List<EtapeRecetteDto> dtos);

    List<Ustensile> toUstensiles(List<UstensileRecetteDto> dtos);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "texte", source = "texte")
    Ingredient toIngredient(IngredientRecetteDto dto);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "ordre", source = "ordre")
    @Mapping(target = "texte", source = "texte")
    Etape toEtape(EtapeRecetteDto dto);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "texte", source = "texte")
    Ustensile toUstensile(UstensileRecetteDto dto);

    /** Assemblage initial uniquement : ID/version/dates/auteur/collections ne sont pas copiés. */
    @BeanMapping(ignoreByDefault = true)
    @ChampsEditables
    Recette toEntity(RecetteEcritureDto dto, @Context EntityReferences references);

    @ChampsEditables
    @BeanMapping(ignoreByDefault = true)
    void replace(RecetteEcritureDto dto, @MappingTarget Recette entity, @Context EntityReferences references);

    /**
     * Seuls les champs envoyés sont recopiés (ConditionsPatch) ; un null envoyé efface.
     * IGNORE : un champ non envoyé ne touche pas l'entité (SET_TO_NULL l'effacerait).
     */
    @ChampsEditables
    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void patch(RecetteModificationDto dto, @MappingTarget Recette entity, @Context EntityReferences references);

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "auteurId", source = "auteur", qualifiedByName = "identifier")
    @Mapping(target = "auteurPseudo", source = "auteur.pseudo")
    @Mapping(target = "auteurImgId", source = "auteur.img", qualifiedByName = "identifier")
    @Mapping(target = "auteurImgFichier", source = "auteur.img.cleFichier")
    @Mapping(target = "imgId", source = "img", qualifiedByName = "identifier")
    @Mapping(target = "imgFichier", source = "img.cleFichier")
    @interface RelationsSortie {}

    /** Liste blanche partagée, définie une seule fois pour cette ressource. */
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.CLASS)
    @Mapping(target = "titre", source = "titre")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "categorie", source = "categorie")
    @Mapping(target = "etat", source = "etat")
    @Mapping(target = "preparationMinutes", source = "preparationMinutes")
    @Mapping(target = "cuissonMinutes", source = "cuissonMinutes")
    @Mapping(target = "reposMinutes", source = "reposMinutes")
    @Mapping(target = "portions", source = "portions")
    @Mapping(target = "conseils", source = "conseils")
    @Mapping(target = "img", source = "imgId", qualifiedByName = "reference")
    @interface ChampsEditables {}
}
