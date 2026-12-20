package com.biblioteca.dto;

// Risultato della query "libri piu' prestati" (usata direttamente dalla query JPQL)
public record TopItemResponse(Long itemId, String title, Long totalLoans) {
}
