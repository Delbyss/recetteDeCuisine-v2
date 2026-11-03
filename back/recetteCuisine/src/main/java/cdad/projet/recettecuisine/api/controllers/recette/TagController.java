package cdad.projet.recettecuisine.api.controllers.recette;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.api.dtos.recette.tag.TagEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.tag.TagLectureDto;
import cdad.projet.recettecuisine.api.dtos.recette.tag.TagModificationDto;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.api.mappers.recette.TagMapper;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.service.recette.TagService;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tags/")
public class TagController extends CrudControllerSupport<Tag, Long, TagEcritureDto, TagModificationDto, TagLectureDto> {
    private final TagService tags;

    public TagController(TagService service, TagMapper mapper, EntityReferences references, PatchSupport patches) {
        super(service, mapper, references, patches);
        this.tags = service;
    }
    @GetMapping
    public ResponseEntity<PagedModel<TagLectureDto>> getAll(@ParameterObject Pageable pageable) { return list(pageable); }
    @GetMapping("{id}/")
    public ResponseEntity<TagLectureDto> getById(@PathVariable Long id) { return read(id); }
    @PostMapping
    public ResponseEntity<TagLectureDto> post(@Valid @RequestBody TagEcritureDto request) {
        var result = tags.findOrCreate(request.getNom());
        return ResponseEntity.status(result.created() ? 201 : 200).body(mapper.toDto(result.tag()));
    }
}
