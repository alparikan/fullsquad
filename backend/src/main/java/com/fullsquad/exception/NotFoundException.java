package com.fullsquad.exception;

/** Mapped to HTTP NOT_FOUND by {@link GlobalExceptionHandler}. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
