package com.bookstore.api;

import com.bookstore.dao.BookDAO;
import com.bookstore.dao.CartDAO;
import com.bookstore.dto.CartItemRequest;
import com.bookstore.dto.CartResponse;
import com.bookstore.exception.InsufficientStockException;
import com.bookstore.exception.ResourceNotFoundException;
import com.bookstore.exception.ValidationException;
import com.bookstore.service.CartService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** REST endpoints for the session cart: /api/cart and /api/cart/items/{bookId}. */
@WebServlet({"/api/cart", "/api/cart/items/*"})
public class CartApiServlet extends HttpServlet {

    private CartService cartService;

    public CartApiServlet() {
    }

    CartApiServlet(CartService cartService) {
        this.cartService = cartService;
    }

    @Override
    public void init() {
        if (cartService == null) {
            cartService = new CartService(new CartDAO(), new BookDAO());
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        JsonUtil.writeJson(resp, 200, CartResponse.fromSummary(cartService.getCart(sessionId(req))));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            CartItemRequest payload = JsonUtil.getMapper().readValue(req.getInputStream(), CartItemRequest.class);
            String sessionId = sessionId(req);
            cartService.addToCart(sessionId, payload.getBookId(), payload.getQuantity());
            JsonUtil.writeJson(resp, 201, CartResponse.fromSummary(cartService.getCart(sessionId)));
        } catch (InsufficientStockException e) {
            JsonUtil.writeException(resp, 409, e.getMessage(), e);
        } catch (ResourceNotFoundException e) {
            JsonUtil.writeException(resp, 404, e.getMessage(), e);
        } catch (ValidationException e) {
            JsonUtil.writeException(resp, 400, e.getMessage(), e);
        } catch (IOException e) {
            JsonUtil.writeException(resp, 400, "Invalid request body", e);
        }
    }

    /** javax HttpServlet (Servlet 4.0) has no doPatch hook, so PATCH is dispatched manually. */
    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp)
            throws javax.servlet.ServletException, IOException {
        if ("PATCH".equalsIgnoreCase(req.getMethod())) {
            doPatch(req, resp);
        } else {
            super.service(req, resp);
        }
    }

    protected void doPatch(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Integer bookId = parseBookId(req);
        if (bookId == null) {
            JsonUtil.writeError(resp, 400, "Book id must be a number");
            return;
        }
        try {
            CartItemRequest payload = JsonUtil.getMapper().readValue(req.getInputStream(), CartItemRequest.class);
            String sessionId = sessionId(req);
            cartService.updateItemQuantity(sessionId, bookId, payload.getQuantity());
            JsonUtil.writeJson(resp, 200, CartResponse.fromSummary(cartService.getCart(sessionId)));
        } catch (InsufficientStockException e) {
            JsonUtil.writeException(resp, 409, e.getMessage(), e);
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
        Integer bookId = parseBookId(req);
        if (bookId == null) {
            JsonUtil.writeError(resp, 400, "Book id must be a number");
            return;
        }
        try {
            cartService.removeItem(sessionId(req), bookId);
            resp.setStatus(204);
        } catch (ResourceNotFoundException e) {
            JsonUtil.writeException(resp, 404, e.getMessage(), e);
        } catch (ValidationException e) {
            JsonUtil.writeException(resp, 400, e.getMessage(), e);
        }
    }

    private Integer parseBookId(HttpServletRequest req) {
        String path = req.getPathInfo();
        if (path == null || path.equals("/") || path.equals("/items")) {
            return null;
        }
        String idPart = path.startsWith("/items/") ? path.substring("/items/".length()) : path.substring(1);
        try {
            return Integer.parseInt(idPart);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String sessionId(HttpServletRequest req) {
        return req.getSession().getId();
    }
}
