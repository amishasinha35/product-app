package com.productapp.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import jakarta.validation.ConstraintViolationException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Centralised error handling.
 *
 * Catches the three main validation failure types thrown by Spring:
 *   1. ConstraintViolationException   – @Validated on @RequestParam / @PathVariable
 *   2. MethodArgumentNotValidException – @Valid on @RequestBody DTO
 *   3. HandlerMethodValidationException – Spring 6 method-level validation
 *
 * All return a consistent JSON shape:
 * {
 *   "timestamp": "...",
 *   "status":    400,
 *   "error":     "Validation Failed",
 *   "fields": [
 *     { "field": "name", "message": "must be between 10 and 100 characters" }
 *   ]
 * }
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ── 1. @Validated on @RequestParam / @PathVariable ────────────────────────
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(
            ConstraintViolationException ex) {

        List<Map<String, String>> fieldErrors = ex.getConstraintViolations().stream()
                .map(cv -> {
                    // strip method path prefix from the property path
                    String path = cv.getPropertyPath().toString();
                    String field = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
                    return fieldError(field, cv.getMessage());
                })
                .toList();

        log.warn("Constraint violation: {}", fieldErrors);
        return buildResponse(fieldErrors);
    }

    // ── 2. @Valid on @RequestBody ─────────────────────────────────────────────
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex) {

        List<Map<String, String>> fieldErrors = ex.getBindingResult()
                .getFieldErrors().stream()
                .map(fe -> fieldError(fe.getField(), fe.getDefaultMessage()))
                .toList();

        log.warn("Method argument not valid: {}", fieldErrors);
        return buildResponse(fieldErrors);
    }

    // ── 3. Spring 6 method-level validation ──────────────────────────────────
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, Object>> handleHandlerMethodValidation(
            HandlerMethodValidationException ex) {

        List<Map<String, String>> fieldErrors = ex.getAllValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(err -> fieldError(
                                result.getMethodParameter().getParameterName(),
                                err.getDefaultMessage())))
                .toList();

        log.warn("Handler method validation failed: {}", fieldErrors);
        return buildResponse(fieldErrors);
    }

    // ── Fallback ──────────────────────────────────────────────────────────────
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
        return buildResponse(List.of(fieldError("request", ex.getMessage())));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Map<String, String> fieldError(String field, String message) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("field",   field   != null ? field   : "unknown");
        m.put("message", message != null ? message : "invalid value");
        return m;
    }

    private ResponseEntity<Map<String, Object>> buildResponse(List<Map<String, String>> fieldErrors) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().format(FMT));
        body.put("status",    HttpStatus.BAD_REQUEST.value());
        body.put("error",     "Validation Failed");
        body.put("fields",    fieldErrors);
        return ResponseEntity.badRequest().body(body);
    }
}
