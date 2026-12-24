package com.bookstore.dto;

import com.bookstore.model.Book;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Outgoing JSON representation of a book. */
public class BookResponse {

    private int id;
    private String title;
    private String author;
    private String category;
    private BigDecimal price;
    private int stock;
    private LocalDateTime createdAt;

    public BookResponse() {
    }

    public static BookResponse fromBook(Book book) {
        BookResponse response = new BookResponse();
        response.id = book.getId();
        response.title = book.getTitle();
        response.author = book.getAuthor();
        response.category = book.getCategory();
        response.price = book.getPrice();
        response.stock = book.getStock();
        response.createdAt = book.getCreatedAt();
        return response;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
