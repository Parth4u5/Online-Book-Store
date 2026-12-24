package com.bookstore.service;

import com.bookstore.dao.BookDAO;
import com.bookstore.dao.CartDAO;
import com.bookstore.dto.CartSummary;
import com.bookstore.exception.InsufficientStockException;
import com.bookstore.exception.ResourceNotFoundException;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.Book;
import com.bookstore.model.CartItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.List;

/**
 * Business logic for shopping cart operations and BigDecimal total calculations.
 */
public class CartService {

    private static final Logger log = LoggerFactory.getLogger(CartService.class);

    private final CartDAO cartDAO;
    private final BookDAO bookDAO;

    public CartService(CartDAO cartDAO, BookDAO bookDAO) {
        this.cartDAO = cartDAO;
        this.bookDAO = bookDAO;
    }

    public CartSummary getCart(String sessionId) {
        requireSession(sessionId);
        List<CartItem> items = cartDAO.findBySessionId(sessionId);
        int totalQty = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CartItem item : items) {
            totalQty += item.getQuantity();
            totalAmount = totalAmount.add(item.getSubtotal());
        }
        return new CartSummary(items, totalQty, totalAmount);
    }

    public void addToCart(String sessionId, int bookId, int quantity) {
        requireSession(sessionId);
        if (quantity <= 0) {
            throw new ValidationException("Quantity must be at least 1");
        }

        Book book = bookDAO.findById(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id: " + bookId));

        int currentQty = cartDAO.findItem(sessionId, bookId)
                .map(CartItem::getQuantity)
                .orElse(0);

        if (currentQty + quantity > book.getStock()) {
            throw new InsufficientStockException(
                    "Only " + book.getStock() + " copy/copies available for: " + book.getTitle());
        }

        cartDAO.addOrIncrement(sessionId, bookId, quantity);
        log.debug("Added bookId={} (qty={}) to session={}", bookId, quantity, sessionId);
    }

    public void updateItemQuantity(String sessionId, int bookId, int quantity) {
        requireSession(sessionId);
        if (quantity <= 0) {
            cartDAO.removeItem(sessionId, bookId);
            return;
        }

        Book book = bookDAO.findById(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id: " + bookId));

        if (quantity > book.getStock()) {
            throw new InsufficientStockException(
                    "Only " + book.getStock() + " copy/copies available for: " + book.getTitle());
        }

        if (!cartDAO.updateQuantity(sessionId, bookId, quantity)) {
            throw new ResourceNotFoundException("Book is not in cart: " + bookId);
        }
    }

    public void removeItem(String sessionId, int bookId) {
        requireSession(sessionId);
        if (!cartDAO.removeItem(sessionId, bookId)) {
            throw new ResourceNotFoundException("Book is not in cart: " + bookId);
        }
    }

    /** Moves the anonymous-session cart to the authenticated session id (no-op when unchanged). */
    public void migrateCart(String oldSessionId, String newSessionId) {
        if (oldSessionId == null || oldSessionId.isBlank()
                || newSessionId == null || newSessionId.isBlank()
                || oldSessionId.equals(newSessionId)) {
            return;
        }
        cartDAO.migrateSession(oldSessionId, newSessionId);
        log.debug("Migrated cart {} -> {}", oldSessionId, newSessionId);
    }

    public void clearCart(String sessionId) {
        requireSession(sessionId);
        cartDAO.clearCart(sessionId);
    }

    private void requireSession(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new ValidationException("Session ID is required");
        }
    }
}
