package com.bookstore.dao;

import com.bookstore.exception.InsufficientStockException;
import com.bookstore.model.Book;
import com.bookstore.model.Order;
import com.bookstore.model.OrderItem;
import com.bookstore.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrderDAOTest {

    private BookDAO bookDAO;
    private CartDAO cartDAO;
    private OrderDAO orderDAO;
    private int userId;
    private int bookId1;
    private int bookId2;

    @BeforeEach
    void setUp() throws Exception {
        DataSource ds = TestDatabaseHelper.createAndInitDataSource("bookstore_order_test2");
        bookDAO = new BookDAO(ds);
        cartDAO = new CartDAO(ds);
        orderDAO = new OrderDAO(ds);

        userId = new UserDAO(ds).save(
                new User(0, "Ada Lovelace", "ada@example.com", "hash", "USER")).getId();
        bookId1 = bookDAO.save(new Book(0, "Effective Java", "Joshua Bloch", "Programming",
                new BigDecimal("19.99"), 10)).getId();
        bookId2 = bookDAO.save(new Book(0, "Clean Code", "Robert C. Martin", "Software Engineering",
                new BigDecimal("10.00"), 5)).getId();

        cartDAO.addOrIncrement("s1", bookId1, 2);
        cartDAO.addOrIncrement("s1", bookId2, 1);
    }

    private List<OrderItem> cartItems() {
        return List.of(
                new OrderItem(bookId1, 2, new BigDecimal("19.99")),
                new OrderItem(bookId2, 1, new BigDecimal("10.00")));
    }

    @Test
    void createOrderAtomically_createsOrderDecrementsStockAndClearsCart() {
        Order placed = orderDAO.createOrderAtomically(userId, "s1", cartItems(), new BigDecimal("49.98"));

        assertTrue(placed.getId() > 0);
        assertEquals(userId, placed.getUserId());
        assertEquals(new BigDecimal("49.98"), placed.getTotalAmount());
        assertEquals("PLACED", placed.getStatus());
        assertEquals(2, placed.getItems().size());

        assertEquals(8, bookDAO.findById(bookId1).orElseThrow().getStock());
        assertEquals(4, bookDAO.findById(bookId2).orElseThrow().getStock());
        assertEquals(0, cartDAO.countItems("s1"));

        List<Order> orders = orderDAO.findByUserId(userId);
        assertEquals(1, orders.size());
        assertEquals(placed.getId(), orders.get(0).getId());
        assertEquals(2, orders.get(0).getItems().size());
        assertEquals("Effective Java", orders.get(0).getItems().get(0).getBookTitle());
        assertEquals(2, orders.get(0).getItems().get(0).getQuantity());
    }

    @Test
    void createOrderAtomically_insufficientStockOnSecondItem_rollsBackEverything() {
        List<OrderItem> tooMany = List.of(
                new OrderItem(bookId1, 2, new BigDecimal("19.99")),
                new OrderItem(bookId2, 99, new BigDecimal("10.00")));

        assertThrows(InsufficientStockException.class,
                () -> orderDAO.createOrderAtomically(userId, "s1", tooMany, new BigDecimal("1029.98")));

        // Nothing may have changed: no order, stocks untouched, cart intact.
        assertTrue(orderDAO.findByUserId(userId).isEmpty());
        assertEquals(10, bookDAO.findById(bookId1).orElseThrow().getStock());
        assertEquals(5, bookDAO.findById(bookId2).orElseThrow().getStock());
        assertEquals(3, cartDAO.countItems("s1"));
    }

    @Test
    void findByUserId_returnsEmptyWhenUserHasNoOrders() {
        assertTrue(orderDAO.findByUserId(999).isEmpty());
    }
}
