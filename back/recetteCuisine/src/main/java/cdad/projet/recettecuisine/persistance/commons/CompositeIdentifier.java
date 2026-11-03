package cdad.projet.recettecuisine.persistance.commons;

import java.io.Serializable;

/** Une identité composée n'est utilisable que lorsque toutes ses composantes sont renseignées. */
public interface CompositeIdentifier extends Serializable {
    boolean isComplete();
}
