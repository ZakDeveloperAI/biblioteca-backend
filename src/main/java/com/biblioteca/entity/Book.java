package com.biblioteca.entity;

import jakarta.persistence.*;

@Entity
@DiscriminatorValue("BOOK")
public class Book extends Item {

    @Column(unique = true)
    private String isbn;

    private Integer pages;

    private String publisher;

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public Integer getPages() {
        return pages;
    }

    public void setPages(Integer pages) {
        this.pages = pages;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

}
