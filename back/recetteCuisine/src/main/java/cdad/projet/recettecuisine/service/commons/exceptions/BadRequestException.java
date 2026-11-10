package cdad.projet.recettecuisine.service.commons.exceptions;

/** Demande invalide identifiée par le métier (400). */
public final class BadRequestException extends BusinessException {
    /** Champ du corps en cause (ex. « tags[2] ») ; null = la demande en général. */
    private final String champ;

    public BadRequestException(String clientMessage) { this(null, clientMessage, null); }
    public BadRequestException(String clientMessage, Throwable cause) { this(null, clientMessage, cause); }

    private BadRequestException(String champ, String clientMessage, Throwable cause) {
        super(clientMessage, cause);
        this.champ = champ;
    }

    /** Erreur sur un champ précis : réponse au même format que la validation des DTO (liste « errors »). */
    public static BadRequestException surChamp(String champ, String clientMessage) {
        return new BadRequestException(champ, clientMessage, null);
    }

    public String getChamp() { return champ; }
}
