package cdad.projet.recettecuisine.api.controllers.recette;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.api.dtos.recette.etape.EtapeEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.etape.EtapeLectureDto;
import cdad.projet.recettecuisine.api.dtos.recette.etape.EtapeModificationDto;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.api.mappers.recette.EtapeMapper;
import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.service.recette.EtapeService;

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
@RequestMapping("/api/v1/etapes/")
public class EtapeController extends CrudControllerSupport<Etape, Long, EtapeEcritureDto, EtapeModificationDto, EtapeLectureDto> {
    public EtapeController(EtapeService service, EtapeMapper mapper, EntityReferences references, PatchSupport patches) { super(service, mapper, references, patches); }
    @GetMapping
    public ResponseEntity<PagedModel<EtapeLectureDto>> getAll(@ParameterObject Pageable pageable) { return list(pageable); }
    @GetMapping("{id}/")
    public ResponseEntity<EtapeLectureDto> getById(@PathVariable Long id) { return read(id); }
    @PostMapping
    public ResponseEntity<EtapeLectureDto> post(@Valid @RequestBody EtapeEcritureDto request) { return create(request); }
    @PutMapping("{id}/")
    public ResponseEntity<EtapeLectureDto> put(@PathVariable Long id, @Valid @RequestBody EtapeEcritureDto request) { return replace(id, request); }
    @PatchMapping(value = "{id}/", consumes = "application/json")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", schema = @Schema(implementation = EtapeModificationDto.class)))
    public ResponseEntity<EtapeLectureDto> patch(@PathVariable Long id, @RequestBody JsonNode request) { return modify(id, request, EtapeModificationDto.class); }
    @DeleteMapping("{id}/")
    public ResponseEntity<Void> delete(@PathVariable Long id) { return remove(id); }
}
