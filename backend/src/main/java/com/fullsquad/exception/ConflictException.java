package com.fullsquad.exception;

/** Mapped to HTTP CONFLICT by {@link GlobalExceptionHandler}. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
