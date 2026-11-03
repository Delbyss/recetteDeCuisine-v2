package cdad.projet.recettecuisine.service.commons.exceptions;

/** Erreur métier prévue : le message est destiné au client, la cause reste dans les logs. */
public abstract class BusinessException extends RuntimeException {
    /**
     * @param clientMessage message métier destiné au client, sans détail technique
     */
    protected BusinessException(String clientMessage) {
        super(clientMessage);
    }

    /**
     * @param clientMessage message métier destiné au client, sans détail technique
     * @param cause cause technique conservée pour le diagnostic, jamais envoyée au client
     */
    protected BusinessException(String clientMessage, Throwable cause) {
        super(clientMessage, cause);
    }
}
