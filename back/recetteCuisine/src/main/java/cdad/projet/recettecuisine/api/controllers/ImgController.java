package cdad.projet.recettecuisine.api.controllers;

import cdad.projet.recettecuisine.api.controllers.commons.CrudControllerSupport;
import cdad.projet.recettecuisine.api.dtos.img.ImgLectureDto;
import cdad.projet.recettecuisine.api.mappers.ImgMapper;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.service.img.ImgService;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.time.Duration;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Images : envoi d'un fichier, ma galerie, informations, fichier et suppression. Pas de modification :
 * pour changer l'image d'une recette ou d'un profil, on envoie une nouvelle image puis on change son imgId.
 */
@RestController
@RequestMapping("/api/v1/images/")
public class ImgController {
    private final ImgService images;
    private final ImgMapper mapper;

    public ImgController(ImgService images, ImgMapper mapper) {
        this.images = images;
        this.mapper = mapper;
    }

    /** Ma galerie : mes images (utilisées ou non) et les images par défaut ; visiteur : images par défaut. */
    @GetMapping
    public ResponseEntity<PagedModel<ImgLectureDto>> getAll(@ParameterObject Pageable pageable) {
        return ResponseEntity.ok(new PagedModel<>(images.findAll(CrudControllerSupport.triSurDto(pageable, ImgLectureDto.class, Img.class)).map(mapper::toDto)));
    }

    @GetMapping("{id}/")
    public ResponseEntity<ImgLectureDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(mapper.toDto(images.getById(id)));
    }

    /** Le fichier lui-même (balise <img>) ; mêmes droits que ses informations. Cache privé du navigateur. */
    @GetMapping("{id}/fichier/")
    @ApiResponse(responseCode = "200", description = "Image (JPEG, PNG…)",
            content = @Content(mediaType = "image/*", schema = @Schema(type = "string", format = "binary")))
    public ResponseEntity<byte[]> fichier(@PathVariable Long id) {
        return reponseFichier(images.lireFichier(id), CacheControl.maxAge(Duration.ofHours(1)).cachePrivate());
    }

    /**
     * Le fichier par sa clé (imgFichier, auteurImgFichier… dans les réponses) : c'est l'adresse qu'utilise le front.
     * Sans connexion, car une balise <img> n'envoie pas le jeton ; la clé aléatoire tient lieu de droit (ImgService).
     * Le fichier d'une clé ne change jamais (nouvelle image = nouvelle clé) : gardé longtemps en cache.
     */
    @GetMapping("fichiers/{cle}")
    @ApiResponse(responseCode = "200", description = "Image (JPEG, PNG…)",
            content = @Content(mediaType = "image/*", schema = @Schema(type = "string", format = "binary")))
    public ResponseEntity<byte[]> fichierParCle(@PathVariable String cle) {
        return reponseFichier(images.lireFichierParCle(cle), CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable());
    }

    private static ResponseEntity<byte[]> reponseFichier(ImgService.Fichier fichier, CacheControl cache) {
        return ResponseEntity.ok()
                .cacheControl(cache)
                .contentType(MediaType.parseMediaType(fichier.type().getMediaType()))
                .header("X-Content-Type-Options", "nosniff")
                .body(fichier.octets());
    }

    /** Formulaire multipart, champ « fichier ». */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImgLectureDto> post(@RequestPart("fichier") MultipartFile fichier) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toDto(images.envoyer(fichier)));
    }

    @DeleteMapping("{id}/")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        images.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
