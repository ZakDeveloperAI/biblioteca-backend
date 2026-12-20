package com.biblioteca.dto;

import com.biblioteca.entity.ReservationStatus;

import java.time.LocalDateTime;

public record ReservationResponse(
        Long id,
        Long userId,
        String userEmail,
        Long itemId,
        String itemTitle,
        ReservationStatus status,
        LocalDateTime createdAt
) {
}
