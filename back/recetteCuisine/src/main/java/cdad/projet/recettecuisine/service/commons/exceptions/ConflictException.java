package cdad.projet.recettecuisine.service.commons.exceptions;

/** Un conflit identifié explicitement par le métier, pas toute erreur SQL. */
public final class ConflictException extends BusinessException {
    public ConflictException(String clientMessage) {
        super(clientMessage);
    }

    public ConflictException(String clientMessage, Throwable cause) {
        super(clientMessage, cause);
    }
}
