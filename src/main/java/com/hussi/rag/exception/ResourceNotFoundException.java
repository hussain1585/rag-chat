package com.hussi.rag.exception;

/**
 * Custom exception to represent a resource not found (e.g., a session ID).
 * Used by GlobalExceptionHandler to map to HTTP 404.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
