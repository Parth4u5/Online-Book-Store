package com.bookstore.dto;

import com.bookstore.model.Book;

import java.math.BigDecimal;

/** Incoming JSON payload for creating/updating a book. */
public class BookRequest {

    private String title;
    private String author;
    private String category;
    private BigDecimal price;
    private int stock;

    public BookRequest() {
    }

    public Book toModel() {
        Book book = new Book();
        book.setTitle(title);
        book.setAuthor(author);
        book.setCategory(category);
        book.setPrice(price);
        book.setStock(stock);
        return book;
    }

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
}
