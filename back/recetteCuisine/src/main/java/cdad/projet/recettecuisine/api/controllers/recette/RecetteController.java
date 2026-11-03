package cdad.projet.recettecuisine.api.controllers.recette;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteLectureDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteModificationDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteResumeDto;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.service.recette.RecetteService;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.JsonNode;

/**
 * CRUD simple : la liste renvoie le résumé, le détail inclut ingrédients, étapes et ustensiles.
 * Les listes imbriquées du corps (ingredients, etapes, ustensiles) ne sont pas encore traitées :
 * le contenu se gère par /ingredients/, /etapes/ et /ustensiles/ (voir rapport).
 */
@RestController
@RequestMapping("/api/v1/recettes/")
public class RecetteController extends CrudControllerSupport<Recette, Long, RecetteEcritureDto, RecetteModificationDto, RecetteLectureDto> {
    private final RecetteMapper recetteMapper;

    public RecetteController(RecetteService service, RecetteMapper mapper, EntityReferences references, PatchSupport patches) {
        super(service, mapper, references, patches);
        this.recetteMapper = mapper;
    }

    @GetMapping
    public ResponseEntity<PagedModel<RecetteResumeDto>> getAll(@ParameterObject Pageable pageable) {
        return ResponseEntity.ok(new PagedModel<>(service.findAll(pageable).map(recetteMapper::toResumeDto)));
    }

    @GetMapping("{id}/")
    public ResponseEntity<RecetteLectureDto> getById(@PathVariable Long id) { return read(id); }

    @PostMapping
    public ResponseEntity<RecetteLectureDto> post(@Valid @RequestBody RecetteEcritureDto request) { return create(request); }

    @PutMapping("{id}/")
    public ResponseEntity<RecetteLectureDto> put(@PathVariable Long id, @Valid @RequestBody RecetteEcritureDto request) { return replace(id, request); }

    @PatchMapping(value = "{id}/", consumes = "application/json")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", schema = @Schema(implementation = RecetteModificationDto.class)))
    public ResponseEntity<RecetteLectureDto> patch(@PathVariable Long id, @RequestBody JsonNode request) { return modify(id, request, RecetteModificationDto.class); }

    @DeleteMapping("{id}/")
    public ResponseEntity<Void> delete(@PathVariable Long id) { return remove(id); }
}
