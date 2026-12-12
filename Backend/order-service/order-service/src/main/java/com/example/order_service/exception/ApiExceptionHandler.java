package com.example.order_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> handleStatus(
            ResponseStatusException ex
    ) {
        String message = ex.getReason() == null
                ? "Request failed"
                : ex.getReason();

        return problem(ex.getStatusCode(), message);
    }

    @ExceptionHandler(UpstreamServiceException.class)
    public ResponseEntity<ProblemDetail> handleUpstream(
            UpstreamServiceException ex
    ) {
        return problem(
                HttpStatus.SERVICE_UNAVAILABLE,
                ex.getMessage()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(
            MethodArgumentNotValidException ex
    ) {
        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error ->
                        error.getField() + ": " + error.getDefaultMessage()
                )
                .collect(Collectors.joining("; "));

        return problem(
                HttpStatus.BAD_REQUEST,
                message.isBlank() ? "Validation failed" : message
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleInvalidJson(
            HttpMessageNotReadableException ex
    ) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Request body must contain valid JSON with the expected field types"
        );
    }

    private ResponseEntity<ProblemDetail> problem(
            HttpStatusCode status,
            String message
    ) {
        return ResponseEntity.status(status)
                .body(ProblemDetail.forStatusAndDetail(
                        status,
                        message
                ));
    }
}