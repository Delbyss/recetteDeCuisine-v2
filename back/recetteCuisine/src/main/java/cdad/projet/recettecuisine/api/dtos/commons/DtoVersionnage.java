package cdad.projet.recettecuisine.api.dtos.commons;

import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

/** Version technique en lecture seule, commune aussi aux DTO à clé composée. */
@Getter
@Setter
public abstract class DtoVersionnage {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @CopieContraintes.Exclude
    private Long version;
}
