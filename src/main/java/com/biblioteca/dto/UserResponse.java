package com.biblioteca.dto;

import com.biblioteca.entity.Role;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        String phone,
        String profileImageUrl,
        Role role,
        boolean active,
        LocalDateTime registeredAt
) {
}
