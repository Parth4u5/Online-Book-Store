package com.bookstore.api;

import com.bookstore.exception.ResourceNotFoundException;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.Book;
import com.bookstore.service.BookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookApiServletTest {

    @Mock
    private BookService bookService;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;

    private BookApiServlet servlet;
    private StringWriter body;

    @BeforeEach
    void setUp() {
        servlet = new BookApiServlet(bookService);
        body = new StringWriter();
    }

    private Book sample() {
        return new Book(1, "Effective Java", "Joshua Bloch", "Programming", new BigDecimal("45.00"), 10);
    }

    private ServletInputStream jsonStream(String json) {
        ByteArrayInputStream in = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
        return new ServletInputStream() {
            @Override public int read() { return in.read(); }
            @Override public boolean isFinished() { return in.available() == 0; }
            @Override public boolean isReady() { return true; }
            @Override public void setReadListener(javax.servlet.ReadListener l) { }
        };
    }

    @Test
    void getBooks_returns200JsonArray() throws Exception {
        when(request.getPathInfo()).thenReturn(null);
        when(bookService.getBooks(null, null, 1, 12)).thenReturn(List.of(sample()));
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        servlet.doGet(request, response);

        verify(response).setStatus(200);
        assertTrue(body.toString().contains("Effective Java"), body.toString());
    }

    @Test
    void getBookById_returns200Or404() throws Exception {
        when(request.getPathInfo()).thenReturn("/1");
        when(bookService.getBookById(1)).thenReturn(sample());
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        servlet.doGet(request, response);
        verify(response).setStatus(200);
        assertTrue(body.toString().contains("Joshua Bloch"), body.toString());

        reset(response);
        body = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        when(bookService.getBookById(99)).thenThrow(new ResourceNotFoundException("Book not found with id: 99"));
        when(request.getPathInfo()).thenReturn("/99");

        servlet.doGet(request, response);
        verify(response).setStatus(404);
        assertTrue(body.toString().contains("Book not found"), body.toString());
    }

    @Test
    void getBookById_nonNumeric_returns400() throws Exception {
        when(request.getPathInfo()).thenReturn("/abc");
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        servlet.doGet(request, response);

        verify(response).setStatus(400);
        assertTrue(body.toString().contains("must be a number"), body.toString());
    }

    @Test
    void postBook_validReturns201_invalidReturns400() throws Exception {
        when(request.getInputStream()).thenReturn(jsonStream(
                "{\"title\":\"Clean Code\",\"author\":\"Robert C. Martin\",\"category\":\"Software Engineering\",\"price\":42.00,\"stock\":15}"));
        when(bookService.createBook(any(Book.class))).thenAnswer(inv -> {
            Book b = inv.getArgument(0);
            b.setId(2);
            return b;
        });
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        servlet.doPost(request, response);
        verify(response).setStatus(201);
        assertTrue(body.toString().contains("Clean Code"), body.toString());

        reset(response);
        body = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        when(request.getInputStream()).thenReturn(jsonStream("{\"title\":\"\"}"));
        when(bookService.createBook(any(Book.class))).thenThrow(new ValidationException("Book title is required"));

        servlet.doPost(request, response);
        verify(response).setStatus(400);
    }

    @Test
    void deleteBook_returns204() throws Exception {
        when(request.getPathInfo()).thenReturn("/1");

        servlet.doDelete(request, response);

        verify(response).setStatus(204);
        verify(bookService).deleteBook(1);
    }
}
