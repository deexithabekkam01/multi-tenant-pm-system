package com.saas.pm.backend.config;

/** Simple error response body returned by GlobalExceptionHandler. */
public record ErrorDetail(String error, String message) {
}
