package com.biblioteca.exception;

// 502/503: un servizio esterno (Open Library, Cloudinary) non funziona
public class ExternalApiException extends RuntimeException {
    public ExternalApiException(String message) {
        super(message);
    }
}
