package cdad.projet.recettecuisine.api.controllers.associations;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.dtos.associations.commentaire.CommentaireEcritureDto;
import cdad.projet.recettecuisine.api.dtos.associations.commentaire.CommentaireLectureDto;
import cdad.projet.recettecuisine.api.mappers.associations.CommentaireMapper;
import cdad.projet.recettecuisine.persistance.entities.associations.Commentaire;
import cdad.projet.recettecuisine.service.associations.CommentaireService;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Commentaires d'une recette : plusieurs par personne, l'auteur de la recette compris. Pas de modification ;
 * la suppression garde la ligne sans texte (supprime = true), pour afficher « commentaire supprimé ».
 */
@RestController
@RequestMapping("/api/v1/recettes/{recetteId}/commentaires/")
public class CommentaireController {
    private final CommentaireService commentaires;
    private final CommentaireMapper mapper;

    public CommentaireController(CommentaireService commentaires, CommentaireMapper mapper) {
        this.commentaires = commentaires;
        this.mapper = mapper;
    }

    /** Par défaut dans l'ordre de la discussion (du plus ancien au plus récent). */
    @GetMapping
    public ResponseEntity<PagedModel<CommentaireLectureDto>> getAll(@PathVariable Long recetteId,
            @ParameterObject @PageableDefault(sort = "dateCommentaire") Pageable pageable) {
        var tri = CrudControllerSupport.triSurDto(pageable, CommentaireLectureDto.class, Commentaire.class);
        return ResponseEntity.ok(new PagedModel<>(commentaires.findByRecette(recetteId, tri).map(mapper::toDto)));
    }

    @PostMapping
    public ResponseEntity<CommentaireLectureDto> post(@PathVariable Long recetteId, @Valid @RequestBody CommentaireEcritureDto request) {
        var cree = commentaires.publier(recetteId, mapper.toEntity(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toDto(cree));
    }

    @DeleteMapping("{id}/")
    public ResponseEntity<Void> delete(@PathVariable Long recetteId, @PathVariable Long id) {
        commentaires.supprimer(recetteId, id);
        return ResponseEntity.noContent().build();
    }
}
