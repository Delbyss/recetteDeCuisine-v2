package cdad.projet.recettecuisine.api.dtos.commons;

import cdad.projet.recettecuisine.utils.copiecontraintes.CopieContraintes;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.HashSet;
import java.util.Set;

/**
 * Base des DTO PATCH : version et liste des champs envoyés (voir {@link SuiviPresenceChamps}).
 * Pas d'identifiant : il vient de l'URL. Sert aussi aux ressources à clé composée (avis).
 */
public abstract class DtoModification extends DtoVersionnage implements SuiviPresenceChamps {
    /** Jamais lu ni écrit en JSON : rempli seulement pendant la lecture de la requête. */
    @JsonIgnore
    @CopieContraintes.Exclude
    private final Set<String> champsEnvoyes = new HashSet<>();

    @Override
    public void noterEnvoye(String champ) { champsEnvoyes.add(champ); }

    @Override
    public boolean estEnvoye(String champ) { return champsEnvoyes.contains(champ); }
}
