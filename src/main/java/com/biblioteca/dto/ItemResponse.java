package com.biblioteca.dto;

import java.util.List;

public record ItemResponse(
        Long id,
        String type,
        String title,
        String description,
        String coverUrl,
        Integer publishYear,
        int totalCopies,
        int availableCopies,
        Long categoryId,
        String categoryName,
        List<String> authors,
        Double averageRating,
        // BOOK
        String isbn,
        Integer pages,
        String publisher,
        // MAGAZINE
        Integer issueNumber,
        String issn,
        // DVD
        Integer durationMinutes,
        String director
) {
}
