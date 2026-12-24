package com.bookstore.service;

import com.bookstore.dao.OrderDAO;
import com.bookstore.dto.CartSummary;
import com.bookstore.exception.InsufficientStockException;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.CartItem;
import com.bookstore.model.Order;
import com.bookstore.model.OrderItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private CartService cartService;

    @Mock
    private OrderDAO orderDAO;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(cartService, orderDAO);
    }

    private CartItem item(int bookId, String price, int qty, int stock) {
        CartItem item = new CartItem(bookId, "Book " + bookId, new BigDecimal(price), qty);
        item.setAvailableStock(stock);
        return item;
    }

    @Test
    void placeOrder_delegatesToTransactionalDaoWithItemsAndTotal() {
        CartSummary cart = new CartSummary(
                List.of(item(1, "19.99", 3, 10), item(2, "10.00", 1, 5)), 4, new BigDecimal("69.97"));
        when(cartService.getCart("s1")).thenReturn(cart);
        Order expected = new Order();
        expected.setId(42);
        when(orderDAO.createOrderAtomically(eq(7), eq("s1"), anyList(), eq(new BigDecimal("69.97"))))
                .thenReturn(expected);

        Order placed = orderService.placeOrder(7, "s1");

        assertSame(expected, placed);
        ArgumentCaptor<List<OrderItem>> captor = ArgumentCaptor.forClass(List.class);
        verify(orderDAO).createOrderAtomically(eq(7), eq("s1"), captor.capture(), eq(new BigDecimal("69.97")));
        assertEquals(2, captor.getValue().size());
        assertEquals(1, captor.getValue().get(0).getBookId());
        assertEquals(3, captor.getValue().get(0).getQuantity());
        assertEquals(new BigDecimal("19.99"), captor.getValue().get(0).getUnitPrice());
    }

    @Test
    void placeOrder_rejectsEmptyCartWithoutTouchingDao() {
        when(cartService.getCart("s1")).thenReturn(new CartSummary(List.of(), 0, BigDecimal.ZERO));

        assertThrows(ValidationException.class, () -> orderService.placeOrder(7, "s1"));
        verifyNoInteractions(orderDAO);
    }

    @Test
    void placeOrder_rejectsWhenAnyItemExceedsStock() {
        CartSummary cart = new CartSummary(
                List.of(item(1, "19.99", 2, 10), item(2, "10.00", 6, 5)), 8, new BigDecimal("99.98"));
        when(cartService.getCart("s1")).thenReturn(cart);

        assertThrows(InsufficientStockException.class, () -> orderService.placeOrder(7, "s1"));
        verifyNoInteractions(orderDAO);
    }

    @Test
    void placeOrder_rejectsInvalidUserOrSession() {
        assertThrows(ValidationException.class, () -> orderService.placeOrder(0, "s1"));
        assertThrows(ValidationException.class, () -> orderService.placeOrder(7, " "));
        verifyNoInteractions(cartService, orderDAO);
    }

    @Test
    void getOrdersByUser_delegatesToDao() {
        when(orderDAO.findByUserId(7)).thenReturn(List.of(new Order()));

        assertEquals(1, orderService.getOrdersByUser(7).size());
        assertThrows(ValidationException.class, () -> orderService.getOrdersByUser(0));
    }
}
