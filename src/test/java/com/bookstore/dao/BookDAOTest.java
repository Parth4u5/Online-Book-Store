package com.bookstore.dao;

import com.bookstore.model.Book;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class BookDAOTest {

    private BookDAO bookDAO;

    @BeforeEach
    void setUp() throws Exception {
        DataSource ds = TestDatabaseHelper.createAndInitDataSource("bookstore_book_test");
        bookDAO = new BookDAO(ds);
    }

    @Test
    void saveAndFindById_persistsBookWithGeneratedId() {
        Book book = new Book(0, "Effective Java", "Joshua Bloch", "Programming", new BigDecimal("45.00"), 10);

        Book saved = bookDAO.save(book);

        assertTrue(saved.getId() > 0);
        Optional<Book> found = bookDAO.findById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("Effective Java", found.get().getTitle());
        assertEquals(new BigDecimal("45.00"), found.get().getPrice());
        assertEquals(10, found.get().getStock());
    }

    @Test
    void findById_returnsEmptyWhenMissing() {
        Optional<Book> found = bookDAO.findById(999);
        assertTrue(found.isEmpty());
    }

    @Test
    void searchAndFilter_filtersByQueryCategoryAndPagination() {
        bookDAO.save(new Book(0, "Effective Java", "Joshua Bloch", "Programming", new BigDecimal("45.00"), 5));
        bookDAO.save(new Book(0, "Clean Code", "Robert C. Martin", "Software Engineering", new BigDecimal("40.00"), 8));
        bookDAO.save(new Book(0, "Java Concurrency", "Brian Goetz", "Programming", new BigDecimal("50.00"), 3));

        List<Book> javaProgramming = bookDAO.searchAndFilter("Java", "Programming", 10, 0);
        assertEquals(2, javaProgramming.size());

        List<Book> paged = bookDAO.searchAndFilter("Java", "Programming", 1, 1);
        assertEquals(1, paged.size());
        assertEquals("Java Concurrency", paged.get(0).getTitle());

        assertEquals(2, bookDAO.count("Java", "Programming"));
    }

    @Test
    void updateAndDelete_modifiesAndRemovesBook() {
        Book saved = bookDAO.save(new Book(0, "Old Title", "Author", "General", new BigDecimal("20.00"), 4));
        saved.setTitle("New Title");
        saved.setPrice(new BigDecimal("25.50"));
        saved.setStock(7);

        assertTrue(bookDAO.update(saved));
        Book updated = bookDAO.findById(saved.getId()).orElseThrow();
        assertEquals("New Title", updated.getTitle());
        assertEquals(new BigDecimal("25.50"), updated.getPrice());
        assertEquals(7, updated.getStock());

        assertTrue(bookDAO.delete(saved.getId()));
        assertTrue(bookDAO.findById(saved.getId()).isEmpty());
    }

    @Test
    void findAllCategories_returnsDistinctSortedCategories() {
        bookDAO.save(new Book(0, "Effective Java", "Joshua Bloch", "Programming", new BigDecimal("45.00"), 5));
        bookDAO.save(new Book(0, "MySQL Cookbook", "Paul DuBois", "Databases", new BigDecimal("44.50"), 7));
        bookDAO.save(new Book(0, "Clean Code", "Robert C. Martin", "Programming", new BigDecimal("42.00"), 15));

        assertEquals(List.of("Databases", "Programming"), bookDAO.findAllCategories());
    }
}
