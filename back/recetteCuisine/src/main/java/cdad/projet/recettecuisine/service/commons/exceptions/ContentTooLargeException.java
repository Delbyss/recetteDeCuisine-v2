package cdad.projet.recettecuisine.service.commons.exceptions;

/** Fichier envoyé trop volumineux pour la règle métier (413). */
public final class ContentTooLargeException extends BusinessException {
    public ContentTooLargeException(String clientMessage) { super(clientMessage); }
}
