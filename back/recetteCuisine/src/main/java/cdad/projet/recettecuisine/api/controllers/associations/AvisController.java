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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.JsonNode;

/**
 * Avis d'une recette : une note de 1 à 5 avec un texte facultatif, un seul par personne et par recette.
 * Un avis appartient à sa recette (supprimé avec elle) : ses routes sont rangées sous la recette.
 * L'avis de la personne P sur la recette R : /recettes/R/avis/P/.
 */
@RestController
@RequestMapping("/api/v1/recettes/{recetteId}/avis/")
public class AvisController extends CrudControllerSupport<Avis, CompositeId2Long, AvisEcritureDto, AvisModificationDto, AvisLectureDto> {
    private final AvisService avis;

    public AvisController(AvisService service, AvisMapper mapper, EntityReferences references, PatchSupport patches) {
        super(service, mapper, references, patches);
        this.avis = service;
    }

    @GetMapping
    public ResponseEntity<PagedModel<AvisLectureDto>> getAll(@PathVariable Long recetteId, @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(new PagedModel<>(avis.findByRecette(recetteId, triable(pageable, AvisLectureDto.class)).map(mapper::toDto)));
    }

    @GetMapping("{personneId}/")
    public ResponseEntity<AvisLectureDto> getById(@PathVariable Long recetteId, @PathVariable Long personneId) {
        return read(key(personneId, recetteId));
    }

    /** Mon avis : l'auteur est la personne connectée. */
    @PostMapping
    public ResponseEntity<AvisLectureDto> post(@PathVariable Long recetteId, @Valid @RequestBody AvisEcritureDto request) {
        var cree = avis.donner(recetteId, mapper.toEntity(request, references));
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toDto(cree));
    }

    @PutMapping("{personneId}/")
    public ResponseEntity<AvisLectureDto> put(@PathVariable Long recetteId, @PathVariable Long personneId,
            @Valid @RequestBody AvisEcritureDto request) {
        return replace(key(personneId, recetteId), request);
    }

    @PatchMapping(value = "{personneId}/", consumes = "application/json")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", schema = @Schema(implementation = AvisModificationDto.class)))
    public ResponseEntity<AvisLectureDto> patch(@PathVariable Long recetteId, @PathVariable Long personneId, @RequestBody JsonNode request) {
        return modify(key(personneId, recetteId), request, AvisModificationDto.class);
    }

    /** Seul l'auteur de l'avis le supprime ; la recette redevient modifiable si c'était son dernier avis. */
    @DeleteMapping("{personneId}/")
    public ResponseEntity<Void> delete(@PathVariable Long recetteId, @PathVariable Long personneId) {
        return remove(key(personneId, recetteId));
    }
}
