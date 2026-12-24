package com.bookstore.service;

import com.bookstore.dao.BookDAO;
import com.bookstore.exception.ResourceNotFoundException;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.Book;

import java.math.BigDecimal;
import java.util.List;

/**
 * Business logic and validation for managing and querying books.
 */
public class BookService {

    private static final int DEFAULT_PAGE_SIZE = 12;
    private static final int MAX_PAGE_SIZE = 50;

    private final BookDAO bookDAO;

    public BookService(BookDAO bookDAO) {
        this.bookDAO = bookDAO;
    }

    public List<Book> getBooks(String query, String category, int page, int size) {
        int safePage = Math.max(1, page);
        int safeSize = (size <= 0) ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        int offset = (safePage - 1) * safeSize;
        return bookDAO.searchAndFilter(normalize(query), normalize(category), safeSize, offset);
    }

    public int countBooks(String query, String category) {
        return bookDAO.count(normalize(query), normalize(category));
    }

    public List<String> getAllCategories() {
        return bookDAO.findAllCategories();
    }

    public Book getBookById(int id) {
        if (id <= 0) {
            throw new ValidationException("Book id must be positive");
        }
        return bookDAO.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id: " + id));
    }

    public Book createBook(Book book) {
        validateBook(book);
        return bookDAO.save(book);
    }

    public Book updateBook(int id, Book book) {
        if (id <= 0) {
            throw new ValidationException("Book id must be positive");
        }
        validateBook(book);
        book.setId(id);
        if (!bookDAO.update(book)) {
            throw new ResourceNotFoundException("Book not found with id: " + id);
        }
        return book;
    }

    public void deleteBook(int id) {
        if (id <= 0) {
            throw new ValidationException("Book id must be positive");
        }
        if (!bookDAO.delete(id)) {
            throw new ResourceNotFoundException("Book not found with id: " + id);
        }
    }

    private void validateBook(Book book) {
        if (book == null) {
            throw new ValidationException("Book payload is required");
        }
        if (isBlank(book.getTitle())) {
            throw new ValidationException("Book title is required");
        }
        if (isBlank(book.getAuthor())) {
            throw new ValidationException("Book author is required");
        }
        if (isBlank(book.getCategory())) {
            throw new ValidationException("Book category is required");
        }
        if (book.getPrice() == null || book.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Book price must be greater than zero");
        }
        if (book.getStock() < 0) {
            throw new ValidationException("Book stock cannot be negative");
        }
    }

    private String normalize(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
