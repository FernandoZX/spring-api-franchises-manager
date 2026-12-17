package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.advice;

import com.fernandozx.franchisemanager.domain.exception.BranchAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.exception.ProductNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceHasDependentsException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traduce las excepciones a respuestas HTTP en formato {@code ProblemDetail} (RFC 7807), de modo que
 * los controladores no tienen que capturar errores.
 *
 * <ul>
 *   <li>{@code 404}: recurso inexistente.</li>
 *   <li>{@code 409}: nombre duplicado o borrado de un recurso que aún tiene hijos.</li>
 *   <li>{@code 400}: validación fallida o petición mal formada.</li>
 *   <li>{@code 500}: cualquier error no previsto (el detalle solo va al log).</li>
 * </ul>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** {@code 404}: no existe el recurso. */
    @ExceptionHandler({
            FranchiseNotFoundException.class,
            BranchNotFoundException.class,
            ProductNotFoundException.class
    })
    public ProblemDetail handleNotFound(RuntimeException ex) {
        return problem(HttpStatus.NOT_FOUND, "Resource not found", ex.getMessage());
    }

    /** {@code 409}: no se puede borrar porque el recurso todavía tiene hijos. */
    @ExceptionHandler(ResourceHasDependentsException.class)
    public ProblemDetail handleHasDependents(ResourceHasDependentsException ex) {
        return problem(HttpStatus.CONFLICT, "Resource has dependents", ex.getMessage());
    }

    /** {@code 400}: falló la validación del cuerpo; {@code errors} trae el mensaje de cada campo. */
    @ExceptionHandler(WebExchangeBindException.class)
    public ProblemDetail handleValidation(WebExchangeBindException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getFieldErrors().forEach(error ->
                errors.putIfAbsent(error.getField(), error.getDefaultMessage()));

        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Validation failed",
                "One or more fields are invalid");
        problem.setProperty("errors", errors);
        return problem;
    }

    /** {@code 409}: el nombre ya existe (franquicia global, sucursal dentro de su franquicia o producto dentro de su sucursal). */
    @ExceptionHandler({
            FranchiseAlreadyExistsException.class,
            BranchAlreadyExistsException.class,
            ProductAlreadyExistsException.class
    })
    public ProblemDetail handleAlreadyExists(RuntimeException ex) {
        return problem(HttpStatus.CONFLICT, "Duplicate resource", ex.getMessage());
    }

    /** {@code 409}: red de seguridad si una clave duplicada llega sin traducir desde Mongo. */
    @ExceptionHandler(DuplicateKeyException.class)
    public ProblemDetail handleDuplicate(DuplicateKeyException ex) {
        return problem(HttpStatus.CONFLICT, "Duplicate resource",
                "A resource with the same unique value already exists");
    }

    /** Respeta el estado de errores propios de WebFlux (JSON mal formado, UUID inválido, ruta inexistente, etc.). */
    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleResponseStatus(ResponseStatusException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        String title = status != null ? status.getReasonPhrase() : "Request error";
        return problem(status != null ? status : HttpStatus.INTERNAL_SERVER_ERROR, title, ex.getReason());
    }

    /** {@code 500}: error no previsto; se registra en el log y al cliente solo se le da un mensaje genérico. */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error",
                "An unexpected error occurred");
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ProblemDetail handleParameterValidation(HandlerMethodValidationException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(result -> errors.putIfAbsent(
                result.getMethodParameter().getParameterName(),
                result.getResolvableErrors().getFirst().getDefaultMessage()));
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Validation failed", "One or more parameters are invalid");
        problem.setProperty("errors", errors);
        return problem;
    }

    /** Arma el {@code ProblemDetail} con estado, título y detalle. */
    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
