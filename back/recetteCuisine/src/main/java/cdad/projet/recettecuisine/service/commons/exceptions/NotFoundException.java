package cdad.projet.recettecuisine.service.commons.exceptions;

/** Ressource demandée ou référence fournie introuvable (404). */
public final class NotFoundException extends BusinessException {
    public NotFoundException(String clientMessage) {
        super(clientMessage);
    }

    public NotFoundException(String clientMessage, Throwable cause) {
        super(clientMessage, cause);
    }
}
