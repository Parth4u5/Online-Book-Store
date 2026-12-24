package com.bookstore.dto;

import com.bookstore.model.CartItem;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * Aggregated view of a user's shopping cart.
 */
public class CartSummary {

    private final List<CartItem> items;
    private final int totalQuantity;
    private final BigDecimal totalAmount;

    public CartSummary(List<CartItem> items, int totalQuantity, BigDecimal totalAmount) {
        this.items = Collections.unmodifiableList(items);
        this.totalQuantity = totalQuantity;
        this.totalAmount = totalAmount;
    }

    public List<CartItem> getItems() {
        return items;
    }

    public int getTotalQuantity() {
        return totalQuantity;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }
}
