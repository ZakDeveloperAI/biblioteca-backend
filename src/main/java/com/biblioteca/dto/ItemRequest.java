package com.biblioteca.dto;

import com.biblioteca.entity.ItemType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

// Un solo DTO per BOOK, MAGAZINE e DVD: i campi specifici sono opzionali e
// il service controlla quelli obbligatori in base al tipo.
public record ItemRequest(
        @NotNull(message = "Type is required (BOOK, MAGAZINE or DVD)") ItemType type,
        @NotBlank(message = "Title is required") @Size(max = 255) String title,
        @Size(max = 2000) String description,
        @Min(1000) @Max(2100) Integer publishYear,
        @NotNull(message = "totalCopies is required") @Min(value = 1, message = "totalCopies must be at least 1") @Max(1000) Integer totalCopies,
        @NotNull(message = "categoryId is required") Long categoryId,
        @Size(max = 10) List<@NotBlank @Size(max = 150) String> authors,
        // BOOK
        @Pattern(regexp = "^(\\d{10}|\\d{13})$", message = "ISBN must have 10 or 13 digits") String isbn,
        @Min(1) @Max(10000) Integer pages,
        @Size(max = 150) String publisher,
        // MAGAZINE
        @Min(1) Integer issueNumber,
        @Pattern(regexp = "^\\d{4}-\\d{3}[\\dX]$", message = "ISSN format must be 1234-5678") String issn,
        // DVD
        @Min(1) @Max(1000) Integer durationMinutes,
        @Size(max = 150) String director
) {
}
