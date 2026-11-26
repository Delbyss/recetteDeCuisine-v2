package cdad.projet.recettecuisine.api.controllers.recette;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.dtos.associations.consultation.ConsultationLectureDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteEcritureDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteLectureDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteModificationDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteResumeDto;
import cdad.projet.recettecuisine.api.mappers.associations.ConsultationMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.enums.Categorie;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.service.associations.ConsultationService;
import cdad.projet.recettecuisine.service.associations.FavoriService;
import cdad.projet.recettecuisine.service.recette.RecetteService;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
    private final FavoriService favoris;

    public RecetteController(RecetteService service, RecetteMapper mapper, EntityReferences references,
            ConsultationService consultations, ConsultationMapper consultationMapper, FavoriService favoris) {
        super(service, mapper, references);
        this.recettes = service;
        this.recetteMapper = mapper;
        this.consultations = consultations;
        this.consultationMapper = consultationMapper;
        this.favoris = favoris;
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
     * Les recettes visibles, avec filtres facultatifs et cumulables : ?auteurId= (« mes recettes » : mon id),
     * ?tag=Four,Rapide (la recette a tous ces tags, casse indifférente), ?etat=, ?recherche= (texte contenu dans le titre, le pseudo de
     * l'auteur ou la description, casse indifférente), ?categorie=PLAT, ?dateMin= et ?dateMax= (jours de
     * publication inclus, format 2026-01-31), ?favori=true (mes favoris seulement ; pas connecté : aucun).
     * Tri par popularité : ?sort=popularite,desc. Aucun résultat : page vide, pas 404. Chaque recette dit si elle
     * est dans mes favoris (une requête de plus pour toute la page).
     */
    @GetMapping
    public ResponseEntity<PagedModel<RecetteResumeDto>> getAll(@RequestParam(required = false) Long auteurId,
            @RequestParam(required = false) List<String> tag, @RequestParam(required = false) EtatRecette etat,
            @RequestParam(required = false) String recherche, @RequestParam(required = false) Categorie categorie,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateMin,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateMax,
            @RequestParam(defaultValue = "false") boolean favori, @ParameterObject Pageable pageable) {
        var filtres = new RecetteService.Filtres(auteurId, tag, etat, recherche, categorie, dateMin, dateMax, favori);
        var page = recettes.rechercher(filtres, triable(pageable, RecetteResumeDto.class)).map(recetteMapper::toResumeDto);
        var mesFavoris = favoris.parmiMesFavoris(page.getContent().stream().map(RecetteResumeDto::getId).toList());
        page.forEach(recette -> recette.setFavori(mesFavoris.contains(recette.getId())));
        return ResponseEntity.ok(new PagedModel<>(page));
    }

    /** Le détail dit aussi si la recette est dans mes favoris (cœur de la page). */
    @GetMapping("{id}/")
    public ResponseEntity<RecetteLectureDto> getById(@PathVariable Long id) {
        var recette = recetteMapper.toDto(recettes.getById(id));
        recette.setFavori(favoris.parmiMesFavoris(List.of(id)).contains(id));
        return ResponseEntity.ok(recette);
    }

    @PostMapping
    public ResponseEntity<RecetteLectureDto> post(@Valid @RequestBody RecetteEcritureDto request) {
        var recette = recettes.createWith(() -> recetteMapper.toEntity(request, references), recetteMapper.toContenu(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(recetteMapper.toDto(recette));
    }

    @PutMapping("{id}/")
    public ResponseEntity<RecetteLectureDto> put(@PathVariable Long id, @Valid @RequestBody RecetteEcritureDto request) {
        return ResponseEntity.ok(recetteMapper.toDto(recettes.updateWith(id, replaceChanges(request), recetteMapper.toContenu(request))));
    }

    /** PATCH : @Valid ne vérifie que les champs envoyés, le mapper ne recopie qu'eux (voir SuiviPresenceChamps). */
    @PatchMapping(value = "{id}/", consumes = "application/json")
    public ResponseEntity<RecetteLectureDto> patch(@PathVariable Long id, @Valid @RequestBody RecetteModificationDto request) {
        return ResponseEntity.ok(recetteMapper.toDto(recettes.updateWith(id, patchChanges(request), recetteMapper.toContenu(request))));
    }

    @DeleteMapping("{id}/")
    public ResponseEntity<Void> delete(@PathVariable Long id) { return remove(id); }
}
