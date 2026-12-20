package com.biblioteca.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "First name is required") @Size(max = 80) String firstName,
        @NotBlank(message = "Last name is required") @Size(max = 80) String lastName,
        @Pattern(regexp = "^$|^[+]?[0-9 ]{6,20}$", message = "Phone number is not valid") String phone
) {
}
