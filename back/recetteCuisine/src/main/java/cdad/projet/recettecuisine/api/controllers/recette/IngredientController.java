package cdad.projet.recettecuisine.api.controllers.recette;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.api.dtos.recette.ingredient.IngredientEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.ingredient.IngredientLectureDto;
import cdad.projet.recettecuisine.api.dtos.recette.ingredient.IngredientModificationDto;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.api.mappers.recette.IngredientMapper;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.service.recette.IngredientService;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/v1/ingredients/")
public class IngredientController extends CrudControllerSupport<Ingredient, Long, IngredientEcritureDto, IngredientModificationDto, IngredientLectureDto> {
    public IngredientController(IngredientService service, IngredientMapper mapper, EntityReferences references, PatchSupport patches) { super(service, mapper, references, patches); }
    @GetMapping
    public ResponseEntity<PagedModel<IngredientLectureDto>> getAll(@ParameterObject Pageable pageable) { return list(pageable); }
    @GetMapping("{id}/")
    public ResponseEntity<IngredientLectureDto> getById(@PathVariable Long id) { return read(id); }
    @PostMapping
    public ResponseEntity<IngredientLectureDto> post(@Valid @RequestBody IngredientEcritureDto request) { return create(request); }
    @PutMapping("{id}/")
    public ResponseEntity<IngredientLectureDto> put(@PathVariable Long id, @Valid @RequestBody IngredientEcritureDto request) { return replace(id, request); }
    @PatchMapping(value = "{id}/", consumes = "application/json")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", schema = @Schema(implementation = IngredientModificationDto.class)))
    public ResponseEntity<IngredientLectureDto> patch(@PathVariable Long id, @RequestBody JsonNode request) { return modify(id, request, IngredientModificationDto.class); }
    @DeleteMapping("{id}/")
    public ResponseEntity<Void> delete(@PathVariable Long id) { return remove(id); }
}
