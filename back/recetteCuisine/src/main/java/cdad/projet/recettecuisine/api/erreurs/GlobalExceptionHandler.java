package cdad.projet.recettecuisine.api.erreurs;

import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;
import cdad.projet.recettecuisine.service.commons.exceptions.BusinessException;
import cdad.projet.recettecuisine.service.commons.exceptions.ConflictException;
import cdad.projet.recettecuisine.service.commons.exceptions.ForbiddenException;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import cdad.projet.recettecuisine.service.commons.exceptions.UnauthorizedException;

import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PessimisticLockException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import static cdad.projet.recettecuisine.api.erreurs.ApiProblemResponses.*;

/**
 * Traduit toutes les erreurs MVC en ProblemDetail, rangées par couche d'origine :
 * 1. contrôleur / DTO (saisie), 2. service (métier), 3. authentification, 4. Spring et erreurs 500.
 * Seuls les messages prévus pour le client sont publiés ; les détails techniques restent dans les logs.
 * Les erreurs levées dans les filtres de sécurité passent par auth/config/SecurityErrorHandlers, au même format.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String INVALID_INPUT = "Les données fournies sont invalides.";

    /** Une erreur de saisie : champ et message, jamais la valeur rejetée ni un nom de classe. */
    public record InputError(String field, String message) {}

    // =====================================================================
    // 1. CONTRÔLEUR / DTO — requête mal formée ou invalide (400)
    //    Messages : ceux des annotations des DTO (copiées depuis les entités).
    // =====================================================================

    /** Corps @Valid (POST, PUT) : contraintes des DTO. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException error,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var errors = error.getBindingResult().getAllErrors().stream()
                .map(item -> inputError(item, "$")).toList();
        return handleExceptionInternal(error, validationProblem(errors), headers, status, request);
    }

    /** Paramètres de méthode validés (chemin, requête) ; une valeur de retour invalide est une erreur serveur. */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException error,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (error.isForReturnValue()) return handleExceptionInternal(error, null, headers, status, request);
        var errors = new ArrayList<InputError>();
        for (var result : error.getParameterValidationResults()) {
            String parameter = Objects.toString(result.getMethodParameter().getParameterName(), "$param");
            if (result instanceof ParameterErrors binding) {
                binding.getAllErrors().forEach(item -> errors.add(inputError(item, parameter)));
            } else {
                result.getResolvableErrors().forEach(item -> errors.add(new InputError(parameter,
                        Objects.toString(item.getDefaultMessage(), INVALID_INPUT))));
            }
        }
        error.getCrossParameterValidationResults().forEach(item -> errors.add(new InputError("$",
                Objects.toString(item.getDefaultMessage(), INVALID_INPUT))));
        return handleExceptionInternal(error, validationProblem(errors), headers, status, request);
    }

    /** Validation explicite des seuls champs envoyés en PATCH (PatchSupport). */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> validation(ConstraintViolationException error) {
        for (var violation : error.getConstraintViolations()) {
            for (var node : violation.getPropertyPath()) {
                if (node.getKind() == ElementKind.RETURN_VALUE) return unexpected(error);
            }
        }
        var errors = error.getConstraintViolations().stream()
                .map(item -> new InputError(item.getPropertyPath().toString(), item.getMessage())).toList();
        return new ResponseEntity<>(validationProblem(errors), headers(HttpStatus.BAD_REQUEST, HttpHeaders.EMPTY),
                HttpStatus.BAD_REQUEST);
    }

    /** JSON absent, mal formé, ou valeur impossible à convertir (avant toute validation). */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException error,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(error, problem(status,
                "Le corps JSON est absent, mal formé ou contient une valeur de type ou de format incorrect."),
                headers, status, request);
    }

    /** Paramètre d'URL au mauvais type (ex. /recettes/abc/). */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException error,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String field = error instanceof MethodArgumentTypeMismatchException argument
                ? argument.getName() : Objects.toString(error.getPropertyName(), "$param");
        return handleExceptionInternal(error, validationProblem(List.of(new InputError(field,
                "Le type ou le format de ce paramètre est incorrect."))), headers, status, request);
    }

    /** Paramètre de requête obligatoire absent. */
    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(MissingServletRequestParameterException error,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(error, validationProblem(List.of(new InputError(error.getParameterName(),
                "Ce paramètre est obligatoire."))), headers, status, request);
    }

    // =====================================================================
    // 2. SERVICE — règles métier (400, 401, 403, 404, 409)
    //    Messages : ceux des exceptions métier (service/commons/exceptions) et de KnownConflict.
    // =====================================================================

    /** Chaque exception métier a son statut ; son message est publié tel quel. */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ProblemDetail> business(BusinessException error) {
        HttpStatus status = switch (error) {
            case BadRequestException ignored -> HttpStatus.BAD_REQUEST;
            case UnauthorizedException ignored -> HttpStatus.UNAUTHORIZED;
            case ForbiddenException ignored -> HttpStatus.FORBIDDEN;
            case NotFoundException ignored -> HttpStatus.NOT_FOUND;
            case ConflictException ignored -> HttpStatus.CONFLICT;
            default -> throw new IllegalStateException("Exception métier non associée à un statut", error);
        };
        if (error.getCause() != null) log.warn("Erreur métier : {}", error.getMessage(), error);
        return reply(status, error.getMessage());
    }

    /** Seules les contraintes SQL listées dans KnownConflict deviennent un 409 ; les autres restent des 500. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> integrity(DataIntegrityViolationException error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.hibernate.exception.ConstraintViolationException constraint) {
                var conflict = KnownConflict.fromConstraint(constraint.getConstraintName());
                if (conflict.isPresent()) return reply(HttpStatus.CONFLICT, conflict.get().clientMessage());
            }
        }
        return unexpected(error);
    }

    /** Version JPA périmée : quelqu'un a modifié la ressource entre la lecture et l'écriture. */
    @ExceptionHandler({OptimisticLockingFailureException.class, OptimisticLockException.class,
            org.hibernate.StaleStateException.class})
    public ResponseEntity<ProblemDetail> optimistic(Exception error) {
        log.warn("Conflit de version", error);
        return reply(HttpStatus.CONFLICT, "Cette ressource a changé. Actualisez-la avant de réessayer.");
    }

    /** Verrou SQL non obtenu (écritures concurrentes). */
    @ExceptionHandler({PessimisticLockingFailureException.class, PessimisticLockException.class, LockTimeoutException.class})
    public ResponseEntity<ProblemDetail> locked(Exception error) {
        log.warn("Conflit de verrouillage", error);
        return reply(HttpStatus.CONFLICT, "Cette ressource est en cours de modification. Réessayez dans un instant.");
    }

    // =====================================================================
    // 3. AUTH — Spring Security levé pendant MVC (401, 403)
    //    Messages fixes (ApiProblemResponses), identiques à ceux des filtres de sécurité.
    // =====================================================================

    /** Non connecté, jeton invalide ou identifiants faux (login) : jamais le détail de l'échec. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> unauthenticated(AuthenticationException error) {
        return reply(HttpStatus.UNAUTHORIZED, UNAUTHENTICATED);
    }

    /** Connecté mais accès refusé (levé par Spring Security). */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> forbidden(AccessDeniedException error) {
        return reply(HttpStatus.FORBIDDEN, ACCESS_DENIED);
    }

    // =====================================================================
    // 4. SPRING / 500 — erreurs natives MVC (404, 405, 415...) et imprévus
    //    Les 500 ne publient jamais leur cause : message générique, trace dans les logs.
    // =====================================================================

    /** Tout le reste : panne de mapper, SQL non prévue, ServiceException, bug. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> unexpected(Exception error) {
        // Au commit, JPA peut envelopper un conflit de concurrence ou une entité invalide (ex. tag créé
        // depuis une recette) : ne reconnaître que ces familles précises.
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            // cause != error : validation() renvoie ici une violation non emballée (valeur de retour), sans boucle.
            if (cause != error && cause instanceof ConstraintViolationException violations) return validation(violations);
            if (cause instanceof OptimisticLockingFailureException || cause instanceof OptimisticLockException
                    || cause instanceof org.hibernate.StaleStateException) return optimistic(error);
            if (cause instanceof PessimisticLockingFailureException || cause instanceof PessimisticLockException
                    || cause instanceof LockTimeoutException) return locked(error);
        }
        log.error("Erreur inattendue", error);
        return reply(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR);
    }

    /** Point de sortie des erreurs natives MVC : garde leurs en-têtes (Allow, Accept...), traduit le message. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception error, Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("Erreur interne MVC", error);
            body = problem(status, INTERNAL_ERROR);
        } else if (body == null) {
            String detail = switch (status.value()) {
                case 400 -> "La requête est invalide.";
                case 401 -> UNAUTHENTICATED;
                case 403 -> ACCESS_DENIED;
                case 404 -> "La ressource demandée est introuvable.";
                case 405 -> "Cette méthode HTTP n'est pas autorisée pour cette ressource.";
                case 406 -> "Le format de réponse demandé n'est pas disponible.";
                case 413 -> "Le fichier envoyé est trop volumineux.";
                case 415 -> "Le type de contenu envoyé n'est pas pris en charge.";
                default -> "La requête ne peut pas être traitée.";
            };
            // La raison d'une ResponseStatusException 4xx est un message écrit par notre code.
            if (error instanceof ResponseStatusException response && response.getReason() != null) detail = response.getReason();
            body = problem(status, detail);
        }
        return super.handleExceptionInternal(error, body, headers(status, headers), status, request);
    }

    // =====================================================================
    // Outils de formatage des erreurs de saisie
    // =====================================================================

    private static InputError inputError(ObjectError error, String fallbackField) {
        String field = error instanceof FieldError item ? item.getField() : fallbackField;
        String message = error instanceof FieldError item && item.isBindingFailure()
                ? "Le type ou le format de ce champ est incorrect."
                : Objects.toString(error.getDefaultMessage(), INVALID_INPUT);
        return new InputError(field, message);
    }

    /** Réponse 400 avec la liste triée des erreurs, sans doublons. */
    private static ProblemDetail validationProblem(List<InputError> errors) {
        var problem = problem(HttpStatus.BAD_REQUEST, INVALID_INPUT);
        problem.setProperty("errors", errors.stream().distinct()
                .sorted(Comparator.comparing(InputError::field).thenComparing(InputError::message)).toList());
        return problem;
    }
}
