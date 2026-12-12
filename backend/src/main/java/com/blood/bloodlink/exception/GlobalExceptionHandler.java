package com.blood.bloodlink.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class GlobalExceptionHandler {
    public record ErrorBody(int status, String code, String message) {}

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErrorBody> apiError(ApiException exception) {
        return response(exception.status(), exception.code(), exception.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorBody> invalidBody() {
        return response(400, "VALIDATION_ERROR", "Requête invalide.");
    }

    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class})
    ResponseEntity<ErrorBody> unavailable() {
        return response(503, "SERVICE_UNAVAILABLE", "Service temporairement indisponible.");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ErrorBody> unsupported(HttpMediaTypeNotSupportedException exception, HttpServletRequest request)
            throws HttpMediaTypeNotSupportedException {
        if (!isP0BusinessRoute(request)) throw exception;
        return privateError(415, "UNSUPPORTED_MEDIA_TYPE", "Le corps doit être au format JSON.");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorBody> unexpected(Exception exception, HttpServletRequest request) throws Exception {
        if (!isP0BusinessRoute(request) || exception instanceof ErrorResponse) throw exception;
        return privateError(500, "INTERNAL_ERROR", "Une erreur interne est survenue.");
    }

    private boolean isP0BusinessRoute(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return path.equals("/api/requests") || path.startsWith("/api/requests/")
                || path.equals("/api/interactions") || path.startsWith("/api/interactions/");
    }

    private ResponseEntity<ErrorBody> privateError(int status, String code, String message) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(new ErrorBody(status, code, message));
    }

    private ResponseEntity<ErrorBody> response(int status, String code, String message) {
        return ResponseEntity.status(status).body(new ErrorBody(status, code, message));
    }
}
