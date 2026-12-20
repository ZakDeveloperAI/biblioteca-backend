package com.biblioteca.controller;

import com.biblioteca.dto.ImportBookRequest;
import com.biblioteca.dto.ItemRequest;
import com.biblioteca.dto.ItemResponse;
import com.biblioteca.dto.PageResponse;
import com.biblioteca.dto.TopItemResponse;
import com.biblioteca.entity.ItemType;
import com.biblioteca.service.ItemService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

// Catalogo (libri, riviste, DVD): lettura pubblica, modifica per LIBRARIAN e ADMIN
@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    // Ricerca con filtri combinabili, ordinamento e paginazione
    @GetMapping
    public PageResponse<ItemResponse> search(@RequestParam(required = false) String title,
                                             @RequestParam(required = false) ItemType type,
                                             @RequestParam(required = false) Long categoryId,
                                             @RequestParam(required = false) Boolean onlyAvailable,
                                             @RequestParam(required = false) String author,
                                             @RequestParam(defaultValue = "title") String sortBy,
                                             @RequestParam(defaultValue = "asc") String direction,
                                             @RequestParam(defaultValue = "0") @Min(0) int page,
                                             @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return itemService.search(title, type, categoryId, onlyAvailable, author, sortBy, direction, page, size);
    }

    // Gli oggetti piu' prestati (aggregazione)
    @GetMapping("/top-borrowed")
    public List<TopItemResponse> topBorrowed(@RequestParam(defaultValue = "5") @Min(1) @Max(20) int limit) {
        return itemService.topBorrowed(limit);
    }

    @GetMapping("/{id}")
    public ItemResponse getById(@PathVariable Long id) {
        return itemService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public ItemResponse create(@Valid @RequestBody ItemRequest request) {
        return itemService.create(request);
    }

    // Crea un libro da un ISBN usando l'API di Open Library
    @PostMapping("/import-book")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public ItemResponse importBook(@Valid @RequestBody ImportBookRequest request) {
        return itemService.importBook(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public ItemResponse update(@PathVariable Long id, @Valid @RequestBody ItemRequest request) {
        return itemService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public void delete(@PathVariable Long id) {
        itemService.delete(id);
    }

    // Copertina: upload su Cloudinary
    @PostMapping(value = "/{id}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public ItemResponse uploadCover(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return itemService.updateCover(id, file);
    }
}
