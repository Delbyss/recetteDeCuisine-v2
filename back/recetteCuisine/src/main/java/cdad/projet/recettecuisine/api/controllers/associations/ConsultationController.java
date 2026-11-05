package cdad.projet.recettecuisine.api.controllers.associations;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.dtos.associations.consultation.ConsultationLectureDto;
import cdad.projet.recettecuisine.api.mappers.associations.ConsultationMapper;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.service.associations.ConsultationService;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Mon historique de vues (lecture seule, connecté, seulement les miennes). Une vue s'enregistre par
 * POST /recettes/{id}/vue/ ; les favoris sont à part (/favoris/).
 */
@RestController
@RequestMapping("/api/v1/consultations/")
public class ConsultationController {
    private final ConsultationService consultations;
    private final ConsultationMapper mapper;

    public ConsultationController(ConsultationService consultations, ConsultationMapper mapper) {
        this.consultations = consultations;
        this.mapper = mapper;
    }

    /** Par défaut, la plus récente d'abord. */
    @GetMapping
    public ResponseEntity<PagedModel<ConsultationLectureDto>> getAll(
            @ParameterObject @PageableDefault(sort = "dateDerniereVue", direction = Sort.Direction.DESC) Pageable pageable) {
        var tri = CrudControllerSupport.triSurDto(pageable, ConsultationLectureDto.class, Consultation.class);
        return ResponseEntity.ok(new PagedModel<>(consultations.findAll(tri).map(mapper::toDto)));
    }

    @GetMapping("{recetteId}/")
    public ResponseEntity<ConsultationLectureDto> getById(@PathVariable Long recetteId) {
        return ResponseEntity.ok(mapper.toDto(consultations.getMienne(recetteId)));
    }
}
