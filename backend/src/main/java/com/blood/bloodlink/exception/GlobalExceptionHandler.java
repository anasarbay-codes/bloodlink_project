package com.blood.bloodlink.exception;

import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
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

    private ResponseEntity<ErrorBody> response(int status, String code, String message) {
        return ResponseEntity.status(status).body(new ErrorBody(status, code, message));
    }
}
