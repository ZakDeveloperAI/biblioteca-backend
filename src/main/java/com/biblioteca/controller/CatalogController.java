package com.biblioteca.controller;

import com.biblioteca.dto.AuthorRequest;
import com.biblioteca.dto.CategoryRequest;
import com.biblioteca.entity.Author;
import com.biblioteca.entity.Category;
import com.biblioteca.service.AuthorService;
import com.biblioteca.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Categorie e autori: lettura pubblica, modifica solo per bibliotecari e admin
@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CategoryService categoryService;
    private final AuthorService authorService;

    public CatalogController(CategoryService categoryService, AuthorService authorService) {
        this.categoryService = categoryService;
        this.authorService = authorService;
    }

    @GetMapping("/categories")
    public List<Category> categories() {
        return categoryService.getAll();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public Category createCategory(@Valid @RequestBody CategoryRequest request) {
        return categoryService.create(request);
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public Category updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return categoryService.update(id, request);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteCategory(@PathVariable Long id) {
        categoryService.delete(id);
    }

    @GetMapping("/authors")
    public List<Author> authors() {
        return authorService.getAll();
    }

    @PostMapping("/authors")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('LIBRARIAN','ADMIN')")
    public Author createAuthor(@Valid @RequestBody AuthorRequest request) {
        return authorService.create(request);
    }
}
