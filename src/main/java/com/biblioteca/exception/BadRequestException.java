package com.biblioteca.exception;

// 400: richiesta sbagliata (regola di business violata)
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
