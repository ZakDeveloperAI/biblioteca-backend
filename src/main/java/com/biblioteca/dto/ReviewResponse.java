package com.biblioteca.dto;

import java.time.LocalDateTime;

public record ReviewResponse(
        Long id,
        Long itemId,
        String userName,
        int rating,
        String comment,
        LocalDateTime createdAt
) {
}
