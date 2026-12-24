package com.bookstore.dto;

import com.bookstore.model.CartItem;

import java.math.BigDecimal;
import java.util.List;

/** Outgoing JSON representation of a shopping cart. */
public class CartResponse {

    private List<CartItem> items;
    private int totalQuantity;
    private BigDecimal totalAmount;

    public CartResponse() {
    }

    public static CartResponse fromSummary(CartSummary summary) {
        CartResponse response = new CartResponse();
        response.items = summary.getItems();
        response.totalQuantity = summary.getTotalQuantity();
        response.totalAmount = summary.getTotalAmount();
        return response;
    }

    public List<CartItem> getItems() { return items; }
    public void setItems(List<CartItem> items) { this.items = items; }
    public int getTotalQuantity() { return totalQuantity; }
    public void setTotalQuantity(int totalQuantity) { this.totalQuantity = totalQuantity; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public boolean isEmpty() { return items == null || items.isEmpty(); }
}
