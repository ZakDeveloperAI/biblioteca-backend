package com.biblioteca.dto;

import java.time.LocalDateTime;
import java.util.List;

// Formato UNICO di tutti gli errori dell'API
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        List<String> details
) {
}
