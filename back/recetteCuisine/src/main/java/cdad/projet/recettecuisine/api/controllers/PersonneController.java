package cdad.projet.recettecuisine.api.controllers;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.controllers.commons.PatchSupport;
import cdad.projet.recettecuisine.api.dtos.personne.PersonneEcritureDto;
import cdad.projet.recettecuisine.api.dtos.personne.PersonneInscriptionDto;
import cdad.projet.recettecuisine.api.dtos.personne.PersonneLectureDto;
import cdad.projet.recettecuisine.api.dtos.personne.PersonneModificationDto;
import cdad.projet.recettecuisine.api.mappers.PersonneMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.service.InscriptionService;
import cdad.projet.recettecuisine.service.PersonneService;
import cdad.projet.recettecuisine.service.commons.exceptions.NotImplementedException;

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
 * Profils publics (pseudo, image) et inscription avec hachage du mot de passe ; le mail n'est lisible que par
 * /auth/me/. Pas de suppression de compte dans ce TP (recettes, avis, images et jetons en dépendent).
 */
@RestController
@RequestMapping("/api/v1/personnes/")
public class PersonneController extends CrudControllerSupport<Personne, Long, PersonneEcritureDto, PersonneModificationDto, PersonneLectureDto> {
    private final InscriptionService inscriptions;

    public PersonneController(PersonneService service, PersonneMapper mapper, EntityReferences references,
            InscriptionService inscriptions, PatchSupport patches) {
        super(service, mapper, references, patches);
        this.inscriptions = inscriptions;
    }

    /** Crée un utilisateur ; ni le mot de passe brut ni son hachage ne figurent dans la réponse. */
    @PostMapping
    public ResponseEntity<PersonneLectureDto> post(
            @Valid @RequestBody PersonneInscriptionDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toDto(inscriptions.inscrire(request)));
    }

    @GetMapping
    public ResponseEntity<PagedModel<PersonneLectureDto>> getAll(@ParameterObject Pageable pageable) { return list(pageable); }

    @GetMapping("{id}/")
    public ResponseEntity<PersonneLectureDto> getById(@PathVariable Long id) { return read(id); }

    @PutMapping("{id}/")
    public ResponseEntity<PersonneLectureDto> put(@PathVariable Long id, @Valid @RequestBody PersonneEcritureDto request) { return replace(id, request); }

    @PatchMapping(value = "{id}/", consumes = "application/json")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", schema = @Schema(implementation = PersonneModificationDto.class)))
    public ResponseEntity<PersonneLectureDto> patch(@PathVariable Long id, @RequestBody JsonNode request) { return modify(id, request, PersonneModificationDto.class); }

    /** Prévu mais pas disponible dans ce TP : répond toujours 501 (le mot de passe n'est modifiable nulle part). */
    @PutMapping("{id}/mot-de-passe/")
    public ResponseEntity<Void> motDePasse(@PathVariable Long id) {
        throw new NotImplementedException("Le changement de mot de passe n'est pas disponible.");
    }
}
