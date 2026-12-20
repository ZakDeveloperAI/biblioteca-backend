package com.biblioteca.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ImportBookRequest(
        @NotBlank(message = "ISBN is required")
        @Pattern(regexp = "^(\\d{10}|\\d{13})$", message = "ISBN must have 10 or 13 digits")
        String isbn,

        @NotNull(message = "totalCopies is required") @Min(1) @Max(1000) Integer totalCopies,

        // opzionale: se manca, la categoria viene dedotta dai "subjects" di Open Library
        Long categoryId
) {
}
