package com.bookstore.api;

import com.bookstore.dao.BookDAO;
import com.bookstore.dto.BookRequest;
import com.bookstore.dto.BookResponse;
import com.bookstore.exception.ResourceNotFoundException;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.Book;
import com.bookstore.service.BookService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/** REST endpoints for books: /api/books and /api/books/{id}. */
@WebServlet({"/api/books", "/api/books/*"})
public class BookApiServlet extends HttpServlet {

    private BookService bookService;

    public BookApiServlet() {
    }

    BookApiServlet(BookService bookService) {
        this.bookService = bookService;
    }

    @Override
    public void init() {
        if (bookService == null) {
            bookService = new BookService(new BookDAO());
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer id = parseId(req);
        if (id == null && hasIdPath(req)) {
            JsonUtil.writeError(resp, 400, "Book id must be a number");
            return;
        }
        try {
            if (id == null) {
                List<BookResponse> books = bookService
                        .getBooks(req.getParameter("q"), req.getParameter("category"),
                                parseIntOrDefault(req.getParameter("page"), 1),
                                parseIntOrDefault(req.getParameter("size"), 12))
                        .stream().map(BookResponse::fromBook).collect(Collectors.toList());
                JsonUtil.writeJson(resp, 200, books);
            } else {
                JsonUtil.writeJson(resp, 200, BookResponse.fromBook(bookService.getBookById(id)));
            }
        } catch (ResourceNotFoundException e) {
            JsonUtil.writeException(resp, 404, e.getMessage(), e);
        } catch (ValidationException e) {
            JsonUtil.writeException(resp, 400, e.getMessage(), e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            BookRequest payload = JsonUtil.getMapper().readValue(req.getInputStream(), BookRequest.class);
            Book saved = bookService.createBook(payload.toModel());
            JsonUtil.writeJson(resp, 201, BookResponse.fromBook(saved));
        } catch (ValidationException e) {
            JsonUtil.writeException(resp, 400, e.getMessage(), e);
        } catch (IOException e) {
            JsonUtil.writeException(resp, 400, "Invalid request body", e);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer id = parseId(req);
        if (id == null) {
            JsonUtil.writeError(resp, 400, "Book id must be a number");
            return;
        }
        try {
            BookRequest payload = JsonUtil.getMapper().readValue(req.getInputStream(), BookRequest.class);
            Book updated = bookService.updateBook(id, payload.toModel());
            JsonUtil.writeJson(resp, 200, BookResponse.fromBook(updated));
        } catch (ResourceNotFoundException e) {
            JsonUtil.writeException(resp, 404, e.getMessage(), e);
        } catch (ValidationException e) {
            JsonUtil.writeException(resp, 400, e.getMessage(), e);
        } catch (IOException e) {
            JsonUtil.writeException(resp, 400, "Invalid request body", e);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer id = parseId(req);
        if (id == null) {
            JsonUtil.writeError(resp, 400, "Book id must be a number");
            return;
        }
        try {
            bookService.deleteBook(id);
            resp.setStatus(204);
        } catch (ResourceNotFoundException e) {
            JsonUtil.writeException(resp, 404, e.getMessage(), e);
        } catch (ValidationException e) {
            JsonUtil.writeException(resp, 400, e.getMessage(), e);
        }
    }

    /** Returns the numeric id from /api/books/{id}, or null when absent/non-numeric. */
    private Integer parseId(HttpServletRequest req) {
        String path = req.getPathInfo();
        if (path == null || path.equals("/")) {
            return null;
        }
        try {
            return Integer.parseInt(path.substring(1));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean hasIdPath(HttpServletRequest req) {
        String path = req.getPathInfo();
        return path != null && !path.equals("/");
    }

    private int parseIntOrDefault(String value, int defaultValue) {
        try {
            return value == null ? defaultValue : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
