package cdad.projet.recettecuisine.api.mappers.associations;

import cdad.projet.recettecuisine.api.dtos.associations.commentaire.CommentaireEcritureDto;
import cdad.projet.recettecuisine.api.dtos.associations.commentaire.CommentaireLectureDto;
import cdad.projet.recettecuisine.api.mappers.DtoMapperConfig;
import cdad.projet.recettecuisine.persistance.entities.associations.Commentaire;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Création et lecture seulement : un commentaire n'est jamais modifié. */
@Mapper(config = DtoMapperConfig.class)
public interface CommentaireMapper {
    @Mapping(target = "recetteId", source = "recette", qualifiedByName = "identifier")
    @Mapping(target = "auteurId", source = "auteur", qualifiedByName = "identifier")
    @Mapping(target = "auteurPseudo", source = "auteur.pseudo")
    @Mapping(target = "auteurImgId", source = "auteur.img", qualifiedByName = "identifier")
    @Mapping(target = "auteurImgFichier", source = "auteur.img.cleFichier")
    CommentaireLectureDto toDto(Commentaire entity);

    /** Seulement le texte : CommentaireService.publier fixe l'auteur (moi) et la recette (chemin). */
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "texte", source = "texte")
    Commentaire toEntity(CommentaireEcritureDto dto);
}
