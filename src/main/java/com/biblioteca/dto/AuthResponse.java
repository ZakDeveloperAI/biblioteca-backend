package com.biblioteca.dto;

public record AuthResponse(String token, String type, UserResponse user) {
}
