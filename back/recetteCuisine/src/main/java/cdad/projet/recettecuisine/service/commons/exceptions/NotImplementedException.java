package cdad.projet.recettecuisine.service.commons.exceptions;

/** Fonction prévue mais pas disponible dans ce TP (501), ex. changer son mail ou son mot de passe. */
public final class NotImplementedException extends BusinessException {
    public NotImplementedException(String clientMessage) { super(clientMessage); }
}
