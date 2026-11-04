package cdad.projet.recettecuisine.persistance.repositories;

import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.repositories.commons.BaseRepository;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ImgRepository extends BaseRepository<Img, Long> {
    /**
     * Image que je peux voir : image par défaut du site, ou à moi (même retirée de tout : mon historique),
     * ou utilisée par une recette que je peux voir, ou par un profil. Alias i, paramètre :moi.
     * Un nouvel usage d'image (ex. une image par étape) = une ligne « or exists » de plus ici.
     */
    String VISIBLE = "(i.role = STANDARD or i.proprietaire.id = :moi"
            + " or exists (select 1 from Recette r where r.img = i and " + RecetteRepository.VISIBLE + ")"
            + " or exists (select 1 from Personne p where p.img = i))";

    @Query("select i from Img i where i.id = :id and " + VISIBLE)
    Optional<Img> findVisible(@Param("id") Long id, @Param("moi") Long moi);

    /** Ma galerie : mes images (utilisées ou non) et les images par défaut, pas toutes les images visibles du site. */
    @Query("select i from Img i where i.role = STANDARD or i.proprietaire.id = :moi")
    Page<Img> findMesImages(@Param("moi") Long moi, Pageable pageable);

    Optional<Img> findByCleFichier(String cleFichier);
}
