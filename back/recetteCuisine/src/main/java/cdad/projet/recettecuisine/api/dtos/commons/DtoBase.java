package cdad.projet.recettecuisine.api.dtos.commons;

import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

/** Base des DTO à identifiant Long : identifiant et version sont gérés par le serveur. */
@Getter
@Setter
public abstract class DtoBase extends DtoVersionnage {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private Long id;
}
