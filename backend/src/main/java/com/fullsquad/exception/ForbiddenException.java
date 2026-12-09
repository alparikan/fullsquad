package com.fullsquad.exception;

/** Mapped to HTTP FORBIDDEN by {@link GlobalExceptionHandler}. */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
