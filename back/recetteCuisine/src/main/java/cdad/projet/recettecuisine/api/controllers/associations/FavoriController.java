package cdad.projet.recettecuisine.api.controllers.associations;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.dtos.associations.favori.FavoriEtatDto;
import cdad.projet.recettecuisine.api.dtos.recette.RecetteResumeDto;
import cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.service.associations.FavoriService;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Mes favoris (privés, connecté seulement) : PUT ajoute, DELETE retire, tous deux sans effet si c'est déjà fait.
 * La liste renvoie directement les recettes (résumé), sans appel supplémentaire pour le front.
 */
@RestController
@RequestMapping("/api/v1/")
public class FavoriController {
    private final FavoriService favoris;
    private final RecetteMapper recetteMapper;

    public FavoriController(FavoriService favoris, RecetteMapper recetteMapper) {
        this.favoris = favoris;
        this.recetteMapper = recetteMapper;
    }

    @GetMapping("favoris/")
    public ResponseEntity<PagedModel<RecetteResumeDto>> mesFavoris(@ParameterObject Pageable pageable) {
        var tri = CrudControllerSupport.triSurDto(pageable, RecetteResumeDto.class, Recette.class);
        var page = favoris.mesFavoris(tri).map(recetteMapper::toResumeDto);
        page.forEach(recette -> recette.setFavori(true)); // ma liste de favoris : toutes le sont
        return ResponseEntity.ok(new PagedModel<>(page));
    }

    @GetMapping("recettes/{recetteId}/favori/")
    public ResponseEntity<FavoriEtatDto> etat(@PathVariable Long recetteId) {
        return ResponseEntity.ok(new FavoriEtatDto(recetteId, favoris.estFavori(recetteId)));
    }

    @PutMapping("recettes/{recetteId}/favori/")
    public ResponseEntity<FavoriEtatDto> ajouter(@PathVariable Long recetteId) {
        favoris.ajouter(recetteId);
        return ResponseEntity.ok(new FavoriEtatDto(recetteId, true));
    }

    @DeleteMapping("recettes/{recetteId}/favori/")
    public ResponseEntity<FavoriEtatDto> retirer(@PathVariable Long recetteId) {
        favoris.retirer(recetteId);
        return ResponseEntity.ok(new FavoriEtatDto(recetteId, false));
    }
}
