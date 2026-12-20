package com.biblioteca.dto;

import com.biblioteca.entity.Role;
import jakarta.validation.constraints.NotNull;

public record RoleRequest(@NotNull(message = "Role is required") Role role) {
}
