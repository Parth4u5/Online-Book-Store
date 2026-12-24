package com.bookstore.service;

import com.bookstore.dao.BookDAO;
import com.bookstore.dao.CartDAO;
import com.bookstore.dto.CartSummary;
import com.bookstore.exception.InsufficientStockException;
import com.bookstore.exception.ResourceNotFoundException;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.Book;
import com.bookstore.model.CartItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartDAO cartDAO;

    @Mock
    private BookDAO bookDAO;

    private CartService cartService;

    @BeforeEach
    void setUp() {
        cartService = new CartService(cartDAO, bookDAO);
    }

    @Test
    void getCart_calculatesExactBigDecimalTotalAndEmptyState() {
        when(cartDAO.findBySessionId("s1")).thenReturn(List.of(
                new CartItem(1, "Book A", new BigDecimal("19.99"), 3),
                new CartItem(2, "Book B", new BigDecimal("0.00"), 1)
        ));

        CartSummary summary = cartService.getCart("s1");

        assertFalse(summary.isEmpty());
        assertEquals(4, summary.getTotalQuantity());
        assertEquals(new BigDecimal("59.97"), summary.getTotalAmount());
    }

    @Test
    void getCart_treatsFreeItemAsNonEmptyAndEmptyListAsEmpty() {
        when(cartDAO.findBySessionId("s-free")).thenReturn(List.of(
                new CartItem(2, "Free Ebook", new BigDecimal("0.00"), 1)
        ));
        when(cartDAO.findBySessionId("s-empty")).thenReturn(List.of());

        assertFalse(cartService.getCart("s-free").isEmpty());
        assertTrue(cartService.getCart("s-empty").isEmpty());
    }

    @Test
    void addToCart_rejectsInvalidQuantityOrMissingBook() {
        assertThrows(ValidationException.class, () -> cartService.addToCart("s1", 1, 0));

        when(bookDAO.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> cartService.addToCart("s1", 99, 1));
    }

    @Test
    void addToCart_throwsWhenExceedingStock() {
        Book book = new Book(1, "Effective Java", "Joshua Bloch", "Programming", new BigDecimal("45.00"), 3);
        when(bookDAO.findById(1)).thenReturn(Optional.of(book));
        when(cartDAO.findItem("s1", 1)).thenReturn(Optional.of(new CartItem(1, "Effective Java", new BigDecimal("45.00"), 2)));

        assertThrows(InsufficientStockException.class, () -> cartService.addToCart("s1", 1, 2));
        verify(cartDAO, never()).addOrIncrement(anyString(), anyInt(), anyInt());
    }

    @Test
    void addToCart_succeedsWithinStock() {
        Book book = new Book(1, "Effective Java", "Joshua Bloch", "Programming", new BigDecimal("45.00"), 5);
        when(bookDAO.findById(1)).thenReturn(Optional.of(book));
        when(cartDAO.findItem("s1", 1)).thenReturn(Optional.empty());

        cartService.addToCart("s1", 1, 2);

        verify(cartDAO).addOrIncrement("s1", 1, 2);
    }

    @Test
    void updateItemQuantity_removesWhenZero() {
        cartService.updateItemQuantity("s1", 1, 0);

        verify(cartDAO).removeItem("s1", 1);
        verifyNoInteractions(bookDAO);
    }

    @Test
    void migrateCart_delegatesToDaoAndNoOpsWhenIdsMatch() {
        cartService.migrateCart("old-session", "new-session");
        verify(cartDAO).migrateSession("old-session", "new-session");

        reset(cartDAO);
        cartService.migrateCart("same", "same");
        cartService.migrateCart(null, "new-session");
        cartService.migrateCart("old-session", null);
        verifyNoInteractions(cartDAO);
    }
}
