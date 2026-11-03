package cdad.projet.recettecuisine.api.controllers.recette;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.api.dtos.recette.ustensile.UstensileEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.ustensile.UstensileLectureDto;
import cdad.projet.recettecuisine.api.dtos.recette.ustensile.UstensileModificationDto;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.api.mappers.recette.UstensileMapper;
import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import cdad.projet.recettecuisine.service.recette.UstensileService;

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
@RequestMapping("/api/v1/ustensiles/")
public class UstensileController extends CrudControllerSupport<Ustensile, Long, UstensileEcritureDto, UstensileModificationDto, UstensileLectureDto> {
    public UstensileController(UstensileService service, UstensileMapper mapper, EntityReferences references, PatchSupport patches) { super(service, mapper, references, patches); }
    @GetMapping
    public ResponseEntity<PagedModel<UstensileLectureDto>> getAll(@ParameterObject Pageable pageable) { return list(pageable); }
    @GetMapping("{id}/")
    public ResponseEntity<UstensileLectureDto> getById(@PathVariable Long id) { return read(id); }
    @PostMapping
    public ResponseEntity<UstensileLectureDto> post(@Valid @RequestBody UstensileEcritureDto request) { return create(request); }
    @PutMapping("{id}/")
    public ResponseEntity<UstensileLectureDto> put(@PathVariable Long id, @Valid @RequestBody UstensileEcritureDto request) { return replace(id, request); }
    @PatchMapping(value = "{id}/", consumes = "application/json")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", schema = @Schema(implementation = UstensileModificationDto.class)))
    public ResponseEntity<UstensileLectureDto> patch(@PathVariable Long id, @RequestBody JsonNode request) { return modify(id, request, UstensileModificationDto.class); }
    @DeleteMapping("{id}/")
    public ResponseEntity<Void> delete(@PathVariable Long id) { return remove(id); }
}
