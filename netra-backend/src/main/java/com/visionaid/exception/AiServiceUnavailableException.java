package com.visionaid.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when the Python FastAPI AI engine is unreachable or returns an error.
 *
 * <p>Maps to HTTP 503 Service Unavailable so the mobile client can show a
 * graceful "AI offline" message rather than a generic 500 error.
 */
@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class AiServiceUnavailableException extends RuntimeException {

    /**
     * @param message developer-facing description of the failure
     */
    public AiServiceUnavailableException(String message) {
        super(message);
    }

    /**
     * @param message developer-facing description of the failure
     * @param cause   the underlying connectivity / HTTP error
     */
    public AiServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
