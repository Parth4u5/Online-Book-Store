package com.bookstore.controller;

import com.bookstore.dto.CartSummary;
import com.bookstore.model.Book;
import com.bookstore.service.BookService;
import com.bookstore.service.CartService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookListServletTest {

    @Mock private BookService bookService;
    @Mock private CartService cartService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private HttpSession session;
    @Mock private RequestDispatcher dispatcher;

    private BookListServlet servlet;

    @BeforeEach
    void setUp() {
        servlet = new BookListServlet(bookService, cartService);
        when(request.getSession()).thenReturn(session);
        when(session.getId()).thenReturn("s1");
        when(request.getRequestDispatcher("/WEB-INF/views/books.jsp")).thenReturn(dispatcher);
    }

    @Test
    void doGet_loadsBooksPaginationCategoriesAndCartCountThenForwards() throws Exception {
        List<Book> books = List.of(new Book());
        when(bookService.getBooks(null, null, 1, 12)).thenReturn(books);
        when(bookService.countBooks(null, null)).thenReturn(25);
        when(bookService.getAllCategories()).thenReturn(List.of("Programming", "Databases"));
        when(cartService.getCart("s1")).thenReturn(new CartSummary(List.of(), 2, java.math.BigDecimal.ZERO));

        servlet.doGet(request, response);

        verify(request).setAttribute("books", books);
        verify(request).setAttribute("totalPages", 3);
        verify(request).setAttribute("currentPage", 1);
        verify(request).setAttribute("categories", List.of("Programming", "Databases"));
        verify(request).setAttribute("cartCount", 2);
        verify(dispatcher).forward(request, response);
    }
}
