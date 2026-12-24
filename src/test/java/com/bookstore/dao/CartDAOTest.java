package com.bookstore.dao;

import com.bookstore.model.Book;
import com.bookstore.model.CartItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CartDAOTest {

    private BookDAO bookDAO;
    private CartDAO cartDAO;
    private int bookId1;
    private int bookId2;

    @BeforeEach
    void setUp() throws Exception {
        DataSource ds = TestDatabaseHelper.createAndInitDataSource("bookstore_cart_test");
        bookDAO = new BookDAO(ds);
        cartDAO = new CartDAO(ds);

        bookId1 = bookDAO.save(new Book(0, "Effective Java", "Joshua Bloch", "Programming", new BigDecimal("45.00"), 10)).getId();
        bookId2 = bookDAO.save(new Book(0, "Clean Code", "Robert C. Martin", "Software Engineering", new BigDecimal("40.00"), 5)).getId();
    }

    @Test
    void addOrIncrement_insertsNewItemAndIncrementsExisting() {
        String sessionId = "sess-1";

        cartDAO.addOrIncrement(sessionId, bookId1, 1);
        cartDAO.addOrIncrement(sessionId, bookId1, 2);
        cartDAO.addOrIncrement(sessionId, bookId2, 1);

        List<CartItem> items = cartDAO.findBySessionId(sessionId);
        assertEquals(2, items.size());
        assertEquals(3, items.get(0).getQuantity());
        assertEquals(1, items.get(1).getQuantity());
        assertEquals(4, cartDAO.countItems(sessionId));
    }

    @Test
    void updateQuantity_updatesAndDeletesWhenZeroOrNegative() {
        String sessionId = "sess-2";
        cartDAO.addOrIncrement(sessionId, bookId1, 2);

        assertTrue(cartDAO.updateQuantity(sessionId, bookId1, 5));
        assertEquals(5, cartDAO.findItem(sessionId, bookId1).orElseThrow().getQuantity());

        assertTrue(cartDAO.updateQuantity(sessionId, bookId1, 0));
        assertTrue(cartDAO.findItem(sessionId, bookId1).isEmpty());
    }

    @Test
    void removeItemAndClearCart_removesItemsOnlyForTargetSession() {
        cartDAO.addOrIncrement("sess-a", bookId1, 1);
        cartDAO.addOrIncrement("sess-a", bookId2, 1);
        cartDAO.addOrIncrement("sess-b", bookId1, 1);

        assertTrue(cartDAO.removeItem("sess-a", bookId1));
        assertEquals(1, cartDAO.countItems("sess-a"));

        cartDAO.clearCart("sess-a");
        assertEquals(0, cartDAO.countItems("sess-a"));
        assertEquals(1, cartDAO.countItems("sess-b"));
    }

    @Test
    void migrateSession_movesItemsAndMergesConflictingBook() {
        cartDAO.addOrIncrement("sess-old", bookId1, 2);
        cartDAO.addOrIncrement("sess-old", bookId2, 1);
        cartDAO.addOrIncrement("sess-new", bookId1, 1);

        cartDAO.migrateSession("sess-old", "sess-new");

        assertEquals(0, cartDAO.countItems("sess-old"));
        List<CartItem> merged = cartDAO.findBySessionId("sess-new");
        assertEquals(2, merged.size());
        assertEquals(3, merged.stream().filter(i -> i.getBookId() == bookId1).findFirst().orElseThrow().getQuantity());
        assertEquals(1, merged.stream().filter(i -> i.getBookId() == bookId2).findFirst().orElseThrow().getQuantity());
    }
}
