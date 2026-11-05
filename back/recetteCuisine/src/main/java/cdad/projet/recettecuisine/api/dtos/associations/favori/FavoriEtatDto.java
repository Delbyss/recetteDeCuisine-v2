package cdad.projet.recettecuisine.api.dtos.associations.favori;

/** Cette recette est-elle dans mes favoris ? (page de détail : afficher l'étoile pleine ou vide). */
public record FavoriEtatDto(Long recetteId, boolean favori) {}
