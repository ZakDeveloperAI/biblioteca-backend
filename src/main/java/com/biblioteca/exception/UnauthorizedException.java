package com.biblioteca.exception;

// 401: credenziali sbagliate
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
