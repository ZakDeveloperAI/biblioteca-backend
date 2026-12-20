package com.biblioteca.exception;

// 403: l'utente e' autenticato ma non puo' fare questa operazione
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
