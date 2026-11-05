package cdad.projet.recettecuisine.api.dtos.commons;

import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;
import lombok.Getter;
import lombok.Setter;

/**
 * Verrou de version, commun aussi aux DTO à clé composée. Le serveur la renvoie à chaque lecture ;
 * le front la renvoie telle quelle dans un PUT ou un PATCH. Si la ressource a changé entre-temps
 * (autre onglet, autre personne), la version ne correspond plus : 409 (CrudControllerSupport).
 * Absente du corps : pas de contrôle. Ignorée en POST.
 */
@Getter
@Setter
public abstract class DtoVersionnage {
    @CopieContraintes.Exclude
    private Long version;
}
