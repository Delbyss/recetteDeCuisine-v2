package cdad.projet.recettecuisine.api.controllers.recette;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.dtos.recette.tag.TagLectureDto;
import cdad.projet.recettecuisine.api.mappers.recette.TagMapper;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.service.recette.TagService;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.data.web.SortDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Tags en lecture seule : ceux des recettes que je peux voir. Un tag se crée en l'ajoutant à une recette
 * (par son nom) et disparaît quand plus aucune recette ne l'utilise.
 * Autocomplétion : ?nom=des (début du nom, sans tenir compte de la casse) ; par défaut les plus utilisés d'abord.
 */
@RestController
@RequestMapping("/api/v1/tags/")
public class TagController {
    private final TagService tags;
    private final TagMapper mapper;

    public TagController(TagService tags, TagMapper mapper) {
        this.tags = tags;
        this.mapper = mapper;
    }

    @GetMapping
    public ResponseEntity<PagedModel<TagLectureDto>> getAll(@RequestParam(required = false) String nom,
            @ParameterObject @SortDefault.SortDefaults({
                    @SortDefault(sort = "nombreRecettesPubliques", direction = Sort.Direction.DESC),
                    @SortDefault(sort = "nom")}) Pageable pageable) {
        var tri = CrudControllerSupport.triSurDto(pageable, TagLectureDto.class, Tag.class);
        return ResponseEntity.ok(new PagedModel<>(tags.rechercher(nom, tri).map(mapper::toDto)));
    }

    @GetMapping("{id}/")
    public ResponseEntity<TagLectureDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(mapper.toDto(tags.getById(id)));
    }
}
