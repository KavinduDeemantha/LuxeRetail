package com.luxeretail.user_service.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(UserNotFoundException exception) {
        return ResponseEntity.status(404).body(Map.of("status", 404, "error", exception.getMessage()));
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ResponseEntity<Map<String, Object>> duplicateEmail(EmailAlreadyRegisteredException exception) {
        return ResponseEntity.status(409).body(Map.of("status", 409, "error", exception.getMessage()));
    }

    @ExceptionHandler({InvalidCredentialsException.class, BadCredentialsException.class})
    public ResponseEntity<Map<String, Object>> invalidCredentials(RuntimeException exception) {
        return ResponseEntity.status(401).body(Map.of("status", 401, "error", "Email or password is incorrect"));
    }

    @ExceptionHandler(InvalidCurrentPasswordException.class)
    public ResponseEntity<Map<String, Object>> invalidCurrentPassword(InvalidCurrentPasswordException exception) {
        return ResponseEntity.badRequest().body(Map.of("status", 400, "error", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> invalid(MethodArgumentNotValidException exception) {
        Map<String, String> fields = new HashMap<>();
        exception.getBindingResult().getFieldErrors()
                .forEach(error -> fields.put(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest()
                .body(Map.of("status", 400, "error", "Validation failed", "fields", fields));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> invalidOperation(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("status", 400, "error", exception.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> dataConflict(DataIntegrityViolationException exception) {
        return ResponseEntity.status(409)
                .body(Map.of("status", 409, "error", "The account conflicts with an existing record"));
    }
}
