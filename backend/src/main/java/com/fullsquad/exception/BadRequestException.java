package com.fullsquad.exception;

/** Mapped to HTTP BAD_REQUEST by {@link GlobalExceptionHandler}. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
