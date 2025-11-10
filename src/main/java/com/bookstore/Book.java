package com.bookstore;

/**
 * This is a simple "POJO" (Plain Old Java Object).
 * It just holds the data for one book.
 */
public class Book {

    private String title;
    private double price;

    // Constructor to create a new book
    public Book(String title, double price) {
        this.title = title;
        this.price = price;
    }

    // "Getter" for the title (so cart.jsp can read it)
    public String getTitle() {
        return title;
    }

    // "Getter" for the price (so cart.jsp can read it)
    public double getPrice() {
        return price;
    }
}