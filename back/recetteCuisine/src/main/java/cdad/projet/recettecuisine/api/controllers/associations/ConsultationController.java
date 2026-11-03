package cdad.projet.recettecuisine.api.controllers.associations;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.api.dtos.associations.consultation.ConsultationEcritureDto;
import cdad.projet.recettecuisine.api.dtos.associations.consultation.ConsultationLectureDto;
import cdad.projet.recettecuisine.api.dtos.associations.consultation.ConsultationModificationDto;
import cdad.projet.recettecuisine.api.mappers.associations.ConsultationMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.service.associations.ConsultationService;
import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;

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
@RequestMapping("/api/v1/consultations/")
public class ConsultationController extends CrudControllerSupport<Consultation, CompositeId2Long, ConsultationEcritureDto, ConsultationModificationDto, ConsultationLectureDto> {
    public ConsultationController(ConsultationService service, ConsultationMapper mapper, EntityReferences references, PatchSupport patches) { super(service, mapper, references, patches); }
    @GetMapping
    public ResponseEntity<PagedModel<ConsultationLectureDto>> getAll(@ParameterObject Pageable pageable) { return list(pageable); }
    @GetMapping("{personneId}/{recetteId}/")
    public ResponseEntity<ConsultationLectureDto> getById(@PathVariable Long personneId, @PathVariable Long recetteId) { return read(key(personneId, recetteId)); }
    @PostMapping
    public ResponseEntity<ConsultationLectureDto> post(@Valid @RequestBody ConsultationEcritureDto request) { return create(request); }
    @PutMapping("{personneId}/{recetteId}/")
    public ResponseEntity<ConsultationLectureDto> put(@PathVariable Long personneId, @PathVariable Long recetteId, @Valid @RequestBody ConsultationEcritureDto request) {
        return replace(checkedKey(personneId, recetteId, request.getPersonneId(), request.getRecetteId()), request);
    }
    @PatchMapping(value = "{personneId}/{recetteId}/", consumes = "application/json")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", schema = @Schema(implementation = ConsultationModificationDto.class)))
    public ResponseEntity<ConsultationLectureDto> patch(@PathVariable Long personneId, @PathVariable Long recetteId, @RequestBody JsonNode request) {
        var patch = patches.prepare(request, ConsultationModificationDto.class);
        if (patch.has("personneId")) requireSameId(patch.values().getPersonneId(), personneId);
        if (patch.has("recetteId")) requireSameId(patch.values().getRecetteId(), recetteId);
        if (patch.has("favori") && patch.values().getFavori() == null) {
            throw new BadRequestException("Le statut favori ne peut pas être null.");
        }
        return modify(key(personneId, recetteId), patch);
    }
    @DeleteMapping("{personneId}/{recetteId}/")
    public ResponseEntity<Void> delete(@PathVariable Long personneId, @PathVariable Long recetteId) { return remove(key(personneId, recetteId)); }

}
