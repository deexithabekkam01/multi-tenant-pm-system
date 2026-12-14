package com.saas.pm.backend.config;

/** Thrown when a JWT is malformed, tampered with, or expired. */
public class InvalidJwtTokenException extends RuntimeException {

    public InvalidJwtTokenException(String message) {
        super(message);
    }
}
