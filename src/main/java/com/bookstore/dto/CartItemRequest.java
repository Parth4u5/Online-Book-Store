package com.bookstore.dto;

/** Incoming JSON payload for adding/updating a cart item. */
public class CartItemRequest {

    private int bookId;
    private int quantity;

    public CartItemRequest() {
    }

    public int getBookId() { return bookId; }
    public void setBookId(int bookId) { this.bookId = bookId; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
