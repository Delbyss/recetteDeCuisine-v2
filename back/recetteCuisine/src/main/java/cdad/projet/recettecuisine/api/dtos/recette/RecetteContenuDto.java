package cdad.projet.recettecuisine.api.dtos.recette;

import java.util.List;

/** Collections remplaçables : null signifie absent en PATCH, jamais une suppression. */
public interface RecetteContenuDto {
    List<IngredientRecetteDto> getIngredients();
    List<EtapeRecetteDto> getEtapes();
    List<UstensileRecetteDto> getUstensiles();

    /** Noms des tags : un tag absent est créé (même règle que POST /tags/). */
    List<String> getTags();
}
