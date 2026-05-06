package com.visionaid.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Global exception handler for all Netra REST controllers.
 *
 * <p>Returns consistent JSON error envelopes with {@code timestamp},
 * {@code status}, {@code error}, and {@code message} fields so the
 * mobile client always has a predictable error format.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ── AI Service Unavailable ────────────────────────────────────────────────

    /**
     * Handles the case where the Python YOLO26-Nano engine cannot be reached.
     *
     * @param ex the raised {@link AiServiceUnavailableException}
     * @return 503 response with descriptive message
     */
    @ExceptionHandler(AiServiceUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleAiUnavailable(
            AiServiceUnavailableException ex) {
        log.error("[Netra] AI engine unavailable: {}", ex.getMessage());
        return error(HttpStatus.SERVICE_UNAVAILABLE,
                "AI Service Unavailable",
                ex.getMessage());
    }

    // ── Validation errors ─────────────────────────────────────────────────────

    /**
     * Handles {@code @Valid} constraint violations on request bodies.
     *
     * @param ex the validation exception
     * @return 400 response listing each field error
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
            MethodArgumentNotValidException ex) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, "Validation Failed", details);
    }

    // ── Device not found ──────────────────────────────────────────────────────

    /**
     * Handles requests from unregistered devices.
     *
     * @param ex the raised {@link DeviceNotFoundException}
     * @return 404 response
     */
    @ExceptionHandler(DeviceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleDeviceNotFound(
            DeviceNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "Device Not Found", ex.getMessage());
    }

    // ── HTTP Method Not Supported ─────────────────────────────────────────────

    /**
     * Handles requests with incorrect HTTP methods (e.g., GET instead of POST).
     */
    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotSupported(
            org.springframework.web.HttpRequestMethodNotSupportedException ex) {
        return error(HttpStatus.METHOD_NOT_ALLOWED, "Method Not Allowed", ex.getMessage());
    }

    /**
     * Handles requests with unsupported media types.
     */
    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMediaTypeNotSupported(
            org.springframework.web.HttpMediaTypeNotSupportedException ex) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported Media Type", ex.getMessage());
    }

    /**
     * Handles missing or unreadable request bodies.
     */
    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleMessageNotReadable(
            org.springframework.http.converter.HttpMessageNotReadableException ex) {
        return error(HttpStatus.BAD_REQUEST, "Malformed Request", "Required request body is missing or unreadable.");
    }

    /**
     * Handles requests to unmapped endpoints.
     */
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNoResourceFound(
            org.springframework.web.servlet.resource.NoResourceFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "Not Found", ex.getMessage());
    }

    // ── Catch-all ─────────────────────────────────────────────────────────────

    /**
     * Safety net for any unhandled exception.
     *
     * @param ex the unexpected exception
     * @return 500 response with a generic message (never leaks stack traces)
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneral(Exception ex) {
        log.error("[Netra] Unhandled exception", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error",
                "An unexpected error occurred. Please try again.");
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private ResponseEntity<Map<String, Object>> error(
            HttpStatus status, String error, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status",    status.value());
        body.put("error",     error);
        body.put("message",   message);
        return ResponseEntity.status(status).body(body);
    }
}
