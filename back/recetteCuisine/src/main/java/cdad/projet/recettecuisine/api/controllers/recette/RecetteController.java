package cdad.projet.recettecuisine.api.controllers.recette;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.api.dtos.associations.consultation.ConsultationLectureDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteLectureDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteModificationDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteResumeDto;
import cdad.projet.recettecuisine.api.mappers.associations.ConsultationMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.service.associations.ConsultationService;
import cdad.projet.recettecuisine.service.recette.RecetteService;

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
 * Recette complète : la liste renvoie le résumé, le détail inclut ingrédients, étapes, ustensiles et tags.
 * POST, PUT et PATCH reçoivent aussi les listes (une liste envoyée remplace l'ancienne) ; c'est la seule
 * façon de modifier ingrédients, étapes et ustensiles (routes individuelles retirées le 2026-11-04).
 */
@RestController
@RequestMapping("/api/v1/recettes/")
public class RecetteController extends CrudControllerSupport<Recette, Long, RecetteEcritureDto, RecetteModificationDto, RecetteLectureDto> {
    private final RecetteService recettes;
    private final RecetteMapper recetteMapper;
    private final ConsultationService consultations;
    private final ConsultationMapper consultationMapper;

    public RecetteController(RecetteService service, RecetteMapper mapper, EntityReferences references, PatchSupport patches,
            ConsultationService consultations, ConsultationMapper consultationMapper) {
        super(service, mapper, references, patches);
        this.recettes = service;
        this.recetteMapper = mapper;
        this.consultations = consultations;
        this.consultationMapper = consultationMapper;
    }

    /**
     * Le front l'appelle quand la personne a vraiment regardé la recette (ex. 5 s sur la page) : le back ne voit
     * pas combien de temps la page reste ouverte. Compte une fois par personne ; connecté, pas sa propre recette.
     * Rappeler n'est pas une erreur (200 à chaque fois) : la vue existe déjà, seule sa date change.
     */
    @PostMapping("{id}/vue/")
    public ResponseEntity<ConsultationLectureDto> vue(@PathVariable Long id) {
        return ResponseEntity.ok(consultationMapper.toDto(consultations.enregistrerVue(id)));
    }

    /**
     * Les recettes visibles, avec filtres facultatifs : ?auteurId= (« mes recettes » : mon id) et ?tag= (nom du tag,
     * casse indifférente). Aucun résultat : page vide, pas 404.
     */
    @GetMapping
    public ResponseEntity<PagedModel<RecetteResumeDto>> getAll(@RequestParam(required = false) Long auteurId,
            @RequestParam(required = false) String tag, @ParameterObject Pageable pageable) {
        var page = recettes.rechercher(auteurId, tag, triable(pageable, RecetteResumeDto.class));
        return ResponseEntity.ok(new PagedModel<>(page.map(recetteMapper::toResumeDto)));
    }

    @GetMapping("{id}/")
    public ResponseEntity<RecetteLectureDto> getById(@PathVariable Long id) { return read(id); }

    @PostMapping
    public ResponseEntity<RecetteLectureDto> post(@Valid @RequestBody RecetteEcritureDto request) {
        var recette = recettes.createWith(() -> recetteMapper.toEntity(request, references), recetteMapper.toContenu(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(recetteMapper.toDto(recette));
    }

    @PutMapping("{id}/")
    public ResponseEntity<RecetteLectureDto> put(@PathVariable Long id, @Valid @RequestBody RecetteEcritureDto request) {
        return ResponseEntity.ok(recetteMapper.toDto(recettes.updateWith(id, replaceChanges(request), recetteMapper.toContenu(request))));
    }

    @PatchMapping(value = "{id}/", consumes = "application/json")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", schema = @Schema(implementation = RecetteModificationDto.class)))
    public ResponseEntity<RecetteLectureDto> patch(@PathVariable Long id, @RequestBody JsonNode request) {
        var patch = patches.prepare(request, RecetteModificationDto.class);
        return ResponseEntity.ok(recetteMapper.toDto(recettes.updateWith(id, patchChanges(patch), recetteMapper.toContenu(patch.values()))));
    }

    @DeleteMapping("{id}/")
    public ResponseEntity<Void> delete(@PathVariable Long id) { return remove(id); }
}
