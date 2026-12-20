package com.biblioteca.dto;

import jakarta.validation.constraints.NotNull;

public record ItemIdRequest(@NotNull(message = "itemId is required") Long itemId) {
}
