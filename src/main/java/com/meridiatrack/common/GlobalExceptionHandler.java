package com.meridiatrack.common;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.StringUtils;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.meridiatrack.common.ApiError.FieldErrorDetail;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.core.JacksonException;

/**
 * Gestion centralisée des erreurs : toutes les réponses d'erreur suivent le format {@link ApiError}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String INVALID_REQUEST_MESSAGE = "Requête invalide";
    private static final String UNREADABLE_BODY_MESSAGE = "Corps de requête illisible ou mal formé";
    private static final String INVALID_VALUE_MESSAGE = "Valeur invalide ou mal formée";
    private static final String UNKNOWN_ROUTE_MESSAGE = "Ressource introuvable";
    private static final String METHOD_NOT_ALLOWED_MESSAGE = "Méthode HTTP non autorisée pour cette ressource";
    private static final String UNSUPPORTED_MEDIA_TYPE_MESSAGE = "Type de contenu non supporté (application/json attendu)";
    private static final String DATA_CONFLICT_MESSAGE = "Conflit de données";
    private static final String CONCURRENT_UPDATE_MESSAGE = "Modification concurrente, veuillez réessayer";
    private static final String REJECTED_REQUEST_MESSAGE = "Requête refusée";
    private static final String INTERNAL_ERROR_MESSAGE = "Erreur interne du serveur";

    /** 400 : corps de requête refusé par Bean Validation ({@code @Valid}). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleInvalidBody(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<FieldErrorDetail> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(GlobalExceptionHandler::toFieldErrorDetail)
                .toList();
        return build(HttpStatus.BAD_REQUEST, INVALID_REQUEST_MESSAGE, request, fieldErrors);
    }

    /** 400 : paramètre de méthode (chemin, ou corps validé en même temps) refusé par la validation de méthode. */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> handleInvalidParameters(HandlerMethodValidationException ex,
            HttpServletRequest request) {
        List<FieldErrorDetail> fieldErrors = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            if (result instanceof ParameterErrors errors) {
                for (FieldError error : errors.getFieldErrors()) {
                    fieldErrors.add(toFieldErrorDetail(error));
                }
            } else {
                String name = parameterName(result.getMethodParameter());
                for (MessageSourceResolvable error : result.getResolvableErrors()) {
                    fieldErrors.add(new FieldErrorDetail(name, error.getDefaultMessage()));
                }
            }
        }
        return build(HttpStatus.BAD_REQUEST, INVALID_REQUEST_MESSAGE, request, fieldErrors);
    }

    /** 400 : JSON illisible, valeur d'enum inconnue, date ou nombre mal formé. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException ex,
            HttpServletRequest request) {
        String field = invalidFieldName(ex);
        if (field == null) {
            return build(HttpStatus.BAD_REQUEST, UNREADABLE_BODY_MESSAGE, request, List.of());
        }
        return build(HttpStatus.BAD_REQUEST, INVALID_REQUEST_MESSAGE, request,
                List.of(new FieldErrorDetail(field, INVALID_VALUE_MESSAGE)));
    }

    /** 400 : champ refusé par une règle de validation de la couche Service. */
    @ExceptionHandler(InvalidFieldException.class)
    public ResponseEntity<ApiError> handleInvalidField(InvalidFieldException ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, INVALID_REQUEST_MESSAGE, request,
                List.of(new FieldErrorDetail(ex.getField(), ex.getMessage())));
    }

    /** 404 : ressource introuvable. */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, List.of());
    }

    /** 409 : règle métier violée. */
    @ExceptionHandler(BusinessRuleViolationException.class)
    public ResponseEntity<ApiError> handleBusinessRule(BusinessRuleViolationException ex,
            HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request, List.of());
    }

    /** 500 : échec technique identifié, avec un message explicite. */
    @ExceptionHandler(TechnicalException.class)
    public ResponseEntity<ApiError> handleTechnical(TechnicalException ex, HttpServletRequest request) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), request, List.of());
    }

    /** 404 : route inconnue (aucun contrôleur ni ressource statique ne correspond). */
    @ExceptionHandler({ NoResourceFoundException.class, NoHandlerFoundException.class })
    public ResponseEntity<ApiError> handleUnknownRoute(Exception ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, UNKNOWN_ROUTE_MESSAGE, request, List.of());
    }

    /** 405 : méthode HTTP non supportée par la route ; l'en-tête {@code Allow} liste les méthodes acceptées. */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request) {
        ResponseEntity<ApiError> response = build(HttpStatus.METHOD_NOT_ALLOWED, METHOD_NOT_ALLOWED_MESSAGE,
                request, List.of());
        Set<HttpMethod> allowed = ex.getSupportedHttpMethods();
        if (allowed == null || allowed.isEmpty()) {
            return response;
        }
        return ResponseEntity.status(response.getStatusCode()).allow(allowed.toArray(HttpMethod[]::new))
                .body(response.getBody());
    }

    /** 415 : type de contenu de la requête non supporté. */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request) {
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, UNSUPPORTED_MEDIA_TYPE_MESSAGE, request, List.of());
    }

    /** 409 : contrainte d'intégrité violée en base (ex. course sur l'unicité du numéro de suivi). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrityViolation(DataIntegrityViolationException ex,
            HttpServletRequest request) {
        LOGGER.warn("Violation d'intégrité des données sur {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.CONFLICT, DATA_CONFLICT_MESSAGE, request, List.of());
    }

    /**
     * 409 : conflit de version détecté hors du service (par exemple au commit), sans numéro de colis
     * ni identifiant disponible. Message neutre : ni nom de classe ni identifiant technique.
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ApiError> handleOptimisticLockingFailure(OptimisticLockingFailureException ex,
            HttpServletRequest request) {
        LOGGER.warn("Modification concurrente détectée sur {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.CONFLICT, CONCURRENT_UPDATE_MESSAGE, request, List.of());
    }

    /**
     * Filet de sécurité. Les autres exceptions du framework qui portent leur propre code HTTP
     * ({@link ErrorResponse}, {@link TypeMismatchException}) le conservent avec un message neutre ;
     * toute autre exception donne un 500 neutre, sans détail technique, et est journalisée.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
        if (ex instanceof HttpMediaTypeNotAcceptableException) {
            // Le client n'accepte pas JSON : aucun corps ne peut lui être renvoyé.
            return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE).build();
        }
        if (ex instanceof TypeMismatchException) {
            return build(HttpStatus.BAD_REQUEST, INVALID_REQUEST_MESSAGE, request, List.of());
        }
        if (ex instanceof ErrorResponse errorResponse) {
            HttpStatus status = HttpStatus.resolve(errorResponse.getStatusCode().value());
            if (status != null && status.is4xxClientError()) {
                return build(status, REJECTED_REQUEST_MESSAGE, request, List.of());
            }
        }
        LOGGER.error("Erreur inattendue sur {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR_MESSAGE, request, List.of());
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String message, HttpServletRequest request,
            List<FieldErrorDetail> fieldErrors) {
        ApiError body = new ApiError(status.value(), status.getReasonPhrase(), message, request.getRequestURI(),
                fieldErrors);
        return ResponseEntity.status(status).body(body);
    }

    /** Erreur de champ Bean Validation convertie au format de la réponse. */
    private static FieldErrorDetail toFieldErrorDetail(FieldError error) {
        return new FieldErrorDetail(error.getField(), error.getDefaultMessage());
    }

    /** Nom du paramètre en erreur : nom déclaré dans {@code @PathVariable}, sinon nom du paramètre Java. */
    private static String parameterName(MethodParameter parameter) {
        PathVariable pathVariable = parameter.getParameterAnnotation(PathVariable.class);
        if (pathVariable != null && StringUtils.hasText(pathVariable.name())) {
            return pathVariable.name();
        }
        return parameter.getParameterName();
    }

    /** Nom du champ JSON à l'origine d'une erreur de lecture, ou {@code null} s'il est inconnu. */
    private static String invalidFieldName(HttpMessageNotReadableException ex) {
        Throwable cause = ex.getCause();
        while (cause != null) {
            if (cause instanceof JacksonException jacksonException && !jacksonException.getPath().isEmpty()) {
                List<JacksonException.Reference> path = jacksonException.getPath();
                return path.get(path.size() - 1).getPropertyName();
            }
            cause = cause.getCause();
        }
        return null;
    }
}
