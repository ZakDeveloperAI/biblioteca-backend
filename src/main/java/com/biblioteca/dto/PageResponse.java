package com.biblioteca.dto;

import org.springframework.data.domain.Page;

import java.util.List;

// Risposta paginata: elementi della pagina e informazioni sulle pagine
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> of(List<T> content, Page<?> page) {
        return new PageResponse<>(content, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
