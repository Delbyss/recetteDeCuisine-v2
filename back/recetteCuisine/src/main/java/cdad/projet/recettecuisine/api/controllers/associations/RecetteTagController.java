package cdad.projet.recettecuisine.api.controllers.associations;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.api.dtos.associations.recettetag.RecetteTagEcritureDto;
import cdad.projet.recettecuisine.api.dtos.associations.recettetag.RecetteTagLectureDto;
import cdad.projet.recettecuisine.api.dtos.associations.recettetag.RecetteTagModificationDto;
import cdad.projet.recettecuisine.api.mappers.associations.RecetteTagMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.service.associations.RecetteTagService;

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
@RequestMapping("/api/v1/recette-tags/")
public class RecetteTagController extends CrudControllerSupport<RecetteTag, CompositeId2Long, RecetteTagEcritureDto, RecetteTagModificationDto, RecetteTagLectureDto> {
    public RecetteTagController(RecetteTagService service, RecetteTagMapper mapper, EntityReferences references, PatchSupport patches) { super(service, mapper, references, patches); }
    @GetMapping
    public ResponseEntity<PagedModel<RecetteTagLectureDto>> getAll(@ParameterObject Pageable pageable) { return list(pageable); }
    @GetMapping("{recetteId}/{tagId}/")
    public ResponseEntity<RecetteTagLectureDto> getById(@PathVariable Long recetteId, @PathVariable Long tagId) { return read(key(recetteId, tagId)); }
    @PostMapping
    public ResponseEntity<RecetteTagLectureDto> post(@Valid @RequestBody RecetteTagEcritureDto request) { return create(request); }
    @PutMapping("{recetteId}/{tagId}/")
    public ResponseEntity<RecetteTagLectureDto> put(@PathVariable Long recetteId, @PathVariable Long tagId, @Valid @RequestBody RecetteTagEcritureDto request) {
        return replace(checkedKey(recetteId, tagId, request.getRecetteId(), request.getTagId()), request);
    }
    @PatchMapping(value = "{recetteId}/{tagId}/", consumes = "application/json")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", schema = @Schema(implementation = RecetteTagModificationDto.class)))
    public ResponseEntity<RecetteTagLectureDto> patch(@PathVariable Long recetteId, @PathVariable Long tagId, @RequestBody JsonNode request) {
        var patch = patches.prepare(request, RecetteTagModificationDto.class);
        if (patch.has("recetteId")) requireSameId(patch.values().getRecetteId(), recetteId);
        if (patch.has("tagId")) requireSameId(patch.values().getTagId(), tagId);
        return modify(key(recetteId, tagId), patch);
    }
    @DeleteMapping("{recetteId}/{tagId}/")
    public ResponseEntity<Void> delete(@PathVariable Long recetteId, @PathVariable Long tagId) { return remove(key(recetteId, tagId)); }

}
