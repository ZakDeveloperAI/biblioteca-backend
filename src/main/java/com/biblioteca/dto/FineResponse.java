package com.biblioteca.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FineResponse(
        Long id,
        Long loanId,
        Long userId,
        String userEmail,
        String itemTitle,
        BigDecimal amount,
        boolean paid,
        LocalDateTime createdAt
) {
}
