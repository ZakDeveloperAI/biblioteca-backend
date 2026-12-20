package com.biblioteca.service;

import com.biblioteca.dto.AuthorRequest;
import com.biblioteca.entity.Author;
import com.biblioteca.exception.ConflictException;
import com.biblioteca.repository.AuthorRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuthorService {

    private final AuthorRepository authorRepository;

    public AuthorService(AuthorRepository authorRepository) {
        this.authorRepository = authorRepository;
    }

    public List<Author> getAll() {
        return authorRepository.findAll(Sort.by("name"));
    }

    public Author create(AuthorRequest request) {
        String name = request.name().trim();
        if (authorRepository.findByNameIgnoreCase(name).isPresent()) {
            throw new ConflictException("Author '" + name + "' already exists");
        }
        Author author = new Author();
        author.setName(name);
        return authorRepository.save(author);
    }
}
