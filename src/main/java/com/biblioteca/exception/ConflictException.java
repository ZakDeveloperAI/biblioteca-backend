package com.biblioteca.exception;

// 409: la richiesta e' corretta ma va in conflitto con lo stato attuale (es. email gia' usata)
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
