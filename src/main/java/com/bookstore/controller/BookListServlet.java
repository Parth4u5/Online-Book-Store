package com.bookstore.controller;

import com.bookstore.dao.BookDAO;
import com.bookstore.dao.CartDAO;
import com.bookstore.service.BookService;
import com.bookstore.service.CartService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * GET /books — searchable, filterable, paginated catalog.
 * Root "/" reaches this servlet via the welcome-file in web.xml;
 * mapping "/" here would hijack Tomcat's default servlet and break
 * static assets under /assets/.
 */
@WebServlet("/books")
public class BookListServlet extends HttpServlet {

    private BookService bookService;
    private CartService cartService;

    public BookListServlet() {
    }

    BookListServlet(BookService bookService, CartService cartService) {
        this.bookService = bookService;
        this.cartService = cartService;
    }

    @Override
    public void init() {
        if (bookService == null) {
            bookService = new BookService(new BookDAO());
        }
        if (cartService == null) {
            cartService = new CartService(new CartDAO(), new BookDAO());
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String query = req.getParameter("q");
        String category = req.getParameter("category");
        int page = ControllerSupport.parseIntOrDefault(req.getParameter("page"), 1);
        int size = ControllerSupport.parseIntOrDefault(req.getParameter("size"), 12);
        if (size <= 0) {
            size = 12;
        }

        int total = bookService.countBooks(query, category);
        int totalPages = Math.max(1, (total + size - 1) / size);

        req.setAttribute("books", bookService.getBooks(query, category, page, size));
        req.setAttribute("categories", bookService.getAllCategories());
        req.setAttribute("currentPage", page);
        req.setAttribute("totalPages", totalPages);
        req.setAttribute("size", size);
        req.setAttribute("q", query == null ? "" : query);
        req.setAttribute("selectedCategory", category == null ? "" : category);
        req.setAttribute("cartCount", ControllerSupport.cartCount(cartService, req));

        req.getRequestDispatcher("/WEB-INF/views/books.jsp").forward(req, resp);
    }
}
