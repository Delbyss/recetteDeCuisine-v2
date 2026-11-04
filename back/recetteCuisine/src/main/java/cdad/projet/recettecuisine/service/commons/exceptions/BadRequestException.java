package cdad.projet.recettecuisine.service.commons.exceptions;

/** Demande invalide identifiée par le métier (400). */
public final class BadRequestException extends BusinessException {
    public BadRequestException(String clientMessage) { super(clientMessage); }
    public BadRequestException(String clientMessage, Throwable cause) { super(clientMessage, cause); }
}
