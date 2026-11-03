package cdad.projet.recettecuisine.api.controllers.associations;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.api.dtos.associations.avis.AvisEcritureDto;
import cdad.projet.recettecuisine.api.dtos.associations.avis.AvisLectureDto;
import cdad.projet.recettecuisine.api.dtos.associations.avis.AvisModificationDto;
import cdad.projet.recettecuisine.api.mappers.associations.AvisMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.service.associations.AvisService;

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
@RequestMapping("/api/v1/avis/")
public class AvisController extends CrudControllerSupport<Avis, CompositeId2Long, AvisEcritureDto, AvisModificationDto, AvisLectureDto> {
    public AvisController(AvisService service, AvisMapper mapper, EntityReferences references, PatchSupport patches) { super(service, mapper, references, patches); }
    @GetMapping
    public ResponseEntity<PagedModel<AvisLectureDto>> getAll(@ParameterObject Pageable pageable) { return list(pageable); }
    @GetMapping("{personneId}/{recetteId}/")
    public ResponseEntity<AvisLectureDto> getById(@PathVariable Long personneId, @PathVariable Long recetteId) { return read(key(personneId, recetteId)); }
    @PostMapping
    public ResponseEntity<AvisLectureDto> post(@Valid @RequestBody AvisEcritureDto request) { return create(request); }
    @PutMapping("{personneId}/{recetteId}/")
    public ResponseEntity<AvisLectureDto> put(@PathVariable Long personneId, @PathVariable Long recetteId, @Valid @RequestBody AvisEcritureDto request) {
        return replace(checkedKey(personneId, recetteId, request.getPersonneId(), request.getRecetteId()), request);
    }
    @PatchMapping(value = "{personneId}/{recetteId}/", consumes = "application/json")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", schema = @Schema(implementation = AvisModificationDto.class)))
    public ResponseEntity<AvisLectureDto> patch(@PathVariable Long personneId, @PathVariable Long recetteId, @RequestBody JsonNode request) {
        var patch = patches.prepare(request, AvisModificationDto.class);
        if (patch.has("personneId")) requireSameId(patch.values().getPersonneId(), personneId);
        if (patch.has("recetteId")) requireSameId(patch.values().getRecetteId(), recetteId);
        return modify(key(personneId, recetteId), patch);
    }
    @DeleteMapping("{personneId}/{recetteId}/")
    public ResponseEntity<Void> delete(@PathVariable Long personneId, @PathVariable Long recetteId) { return remove(key(personneId, recetteId)); }

}
