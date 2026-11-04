package cdad.projet.recettecuisine.service.commons.exceptions;

/** Action interdite à l'utilisateur authentifié (403). */
public final class ForbiddenException extends BusinessException {
    public ForbiddenException(String clientMessage) { super(clientMessage); }
    public ForbiddenException(String clientMessage, Throwable cause) { super(clientMessage, cause); }
}
