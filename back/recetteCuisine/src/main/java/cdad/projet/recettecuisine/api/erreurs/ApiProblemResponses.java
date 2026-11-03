package cdad.projet.recettecuisine.api.erreurs;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

/** Format commun aux réponses MVC et aux filtres Security, sans décider des règles métier. */
public final class ApiProblemResponses {
    public static final String INTERNAL_ERROR = "Une erreur interne est survenue. Contactez l'administrateur si le problème persiste.";
    public static final String UNAUTHENTICATED = "Authentification nécessaire ou invalide.";
    public static final String ACCESS_DENIED = "Accès interdit.";

    private ApiProblemResponses() {}

    /** Le message reçu ici doit déjà être public ; aucune cause ni exception n'est sérialisée. */
    public static ProblemDetail problem(HttpStatusCode status, String publicMessage) {
        return ProblemDetail.forStatusAndDetail(status, publicMessage);
    }

    /** Préserve les en-têtes Spring (Allow, Accept, etc.) sans inventer de challenge HTTP Basic. */
    public static HttpHeaders headers(HttpStatusCode status, HttpHeaders original) {
        var headers = new HttpHeaders();
        headers.putAll(original);
        headers.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        return headers;
    }

    /** Réponse MVC hors exceptions natives de Spring, qui apportent déjà leurs propres en-têtes. */
    public static ResponseEntity<ProblemDetail> reply(HttpStatusCode status, String publicMessage) {
        return new ResponseEntity<>(problem(status, publicMessage), headers(status, HttpHeaders.EMPTY), status);
    }
}
