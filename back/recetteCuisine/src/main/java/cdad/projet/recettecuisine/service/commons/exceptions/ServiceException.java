package cdad.projet.recettecuisine.service.commons.exceptions;

/** Échec technique du service : message et cause réservés aux logs, réponse HTTP générique. */
public class ServiceException extends RuntimeException {
    /**
     * @param technicalMessage message technique réservé aux logs du serveur
     */
    public ServiceException(String technicalMessage) {
        super(technicalMessage);
    }

    /**
     * @param technicalMessage message technique réservé aux logs du serveur
     * @param cause cause technique conservée pour le diagnostic, jamais envoyée au client
     */
    public ServiceException(String technicalMessage, Throwable cause) {
        super(technicalMessage, cause);
    }
}
