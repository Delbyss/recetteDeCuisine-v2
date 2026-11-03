package cdad.projet.recettecuisine.service.commons.exceptions;

/** Authentification nécessaire ou invalide (401). */
public class UnauthorizedException extends BusinessException {
    public UnauthorizedException(String clientMessage) { super(clientMessage); }
    public UnauthorizedException(String clientMessage, Throwable cause) { super(clientMessage, cause); }
}
