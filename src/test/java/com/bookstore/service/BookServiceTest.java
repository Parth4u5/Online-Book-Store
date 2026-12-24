package com.bookstore.service;

import com.bookstore.dao.BookDAO;
import com.bookstore.exception.ResourceNotFoundException;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.Book;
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
class BookServiceTest {

    @Mock
    private BookDAO bookDAO;

    private BookService bookService;

    @BeforeEach
    void setUp() {
        bookService = new BookService(bookDAO);
    }

    @Test
    void getBooks_normalizesPaginationAndBlankFilters() {
        when(bookDAO.searchAndFilter("java", null, 12, 0)).thenReturn(List.of());

        bookService.getBooks("  java ", "   ", 0, 0);

        verify(bookDAO).searchAndFilter("java", null, 12, 0);
    }

    @Test
    void getBookById_throwsWhenNotFound() {
        when(bookDAO.findById(42)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> bookService.getBookById(42));
    }

    @Test
    void createBook_rejectsInvalidFields() {
        Book invalidPrice = new Book(0, "Title", "Author", "Cat", BigDecimal.ZERO, 5);
        assertThrows(ValidationException.class, () -> bookService.createBook(invalidPrice));

        Book negativeStock = new Book(0, "Title", "Author", "Cat", new BigDecimal("10.00"), -1);
        assertThrows(ValidationException.class, () -> bookService.createBook(negativeStock));

        Book blankTitle = new Book(0, " ", "Author", "Cat", new BigDecimal("10.00"), 1);
        assertThrows(ValidationException.class, () -> bookService.createBook(blankTitle));

        verifyNoInteractions(bookDAO);
    }

    @Test
    void createBook_savesValidBook() {
        Book valid = new Book(0, "Effective Java", "Joshua Bloch", "Programming", new BigDecimal("45.00"), 10);
        when(bookDAO.save(valid)).thenReturn(valid);

        Book saved = bookService.createBook(valid);

        assertEquals("Effective Java", saved.getTitle());
        verify(bookDAO).save(valid);
    }

    @Test
    void deleteBook_throwsWhenMissing() {
        when(bookDAO.delete(99)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> bookService.deleteBook(99));
    }
}
