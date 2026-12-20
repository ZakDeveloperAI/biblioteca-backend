package com.biblioteca.service;

import com.biblioteca.exception.ExternalApiException;
import com.biblioteca.exception.NotFoundException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

// API DI TERZE PARTI #1: Open Library (https://openlibrary.org, gratuita, senza chiave).
// Dato un ISBN restituisce titolo, autori, pagine, editore, copertina e categoria del libro.
@Service
public class OpenLibraryService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public OpenLibraryService(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    // Dati del libro letti da Open Library
    public static class BookInfo {
        public String title;
        public List<String> authors = new ArrayList<>();
        public Integer pages;
        public String publisher;
        public Integer publishYear;
        public String coverUrl;
        public String subject;
    }

    // isbn deve essere gia' validato (solo cifre) prima di arrivare qui
    public BookInfo fetchByIsbn(String isbn) {
        String url = "https://openlibrary.org/api/books?bibkeys=ISBN:" + isbn + "&format=json&jscmd=data";

        JsonNode root;
        try {
            String json = restTemplate.getForObject(url, String.class);
            root = objectMapper.readTree(json);
        } catch (RestClientException | java.io.IOException e) {
            throw new ExternalApiException("Open Library is not reachable right now");
        }

        JsonNode book = root.get("ISBN:" + isbn);
        if (book == null) {
            throw new NotFoundException("No book found on Open Library for ISBN " + isbn);
        }

        BookInfo info = new BookInfo();
        info.title = book.path("title").asText("");

        for (JsonNode a : book.path("authors")) {
            info.authors.add(a.path("name").asText());
        }
        if (book.has("number_of_pages")) {
            info.pages = book.get("number_of_pages").asInt();
        }
        if (book.path("publishers").size() > 0) {
            info.publisher = book.path("publishers").get(0).path("name").asText();
        }
        if (book.has("cover")) {
            info.coverUrl = book.path("cover").path("large").asText(null);
        }
        if (book.path("subjects").size() > 0) {
            info.subject = book.path("subjects").get(0).path("name").asText();
        }
        // "publish_date" puo' essere "2009" o "March 3, 2009": prendiamo gli ultimi 4 caratteri se sono cifre
        String date = book.path("publish_date").asText("");
        if (date.length() >= 4 && date.substring(date.length() - 4).matches("\\d{4}")) {
            info.publishYear = Integer.parseInt(date.substring(date.length() - 4));
        }
        return info;
    }
}
