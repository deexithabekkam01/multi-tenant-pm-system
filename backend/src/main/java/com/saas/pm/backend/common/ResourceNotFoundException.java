package com.saas.pm.backend.common;

/**
 * Thrown when a requested resource does not exist or the caller is not allowed to see it.
 * Mapped to HTTP 404 by GlobalExceptionHandler.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
