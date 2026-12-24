package com.bookstore.controller;

import com.bookstore.dao.BookDAO;
import com.bookstore.dao.CartDAO;
import com.bookstore.exception.InsufficientStockException;
import com.bookstore.exception.ResourceNotFoundException;
import com.bookstore.exception.ValidationException;
import com.bookstore.service.CartService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * GET /cart renders the cart; POST /cart mutates it and redirects back
 * (Post-Redirect-Get), so refreshes never re-submit a state change.
 */
@WebServlet("/cart")
public class CartServlet extends HttpServlet {

    private CartService cartService;

    public CartServlet() {
    }

    CartServlet(CartService cartService) {
        this.cartService = cartService;
    }

    @Override
    public void init() {
        if (cartService == null) {
            cartService = new CartService(new CartDAO(), new BookDAO());
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("cart", cartService.getCart(ControllerSupport.sessionId(req)));
        req.setAttribute("cartCount", ControllerSupport.cartCount(cartService, req));
        req.getRequestDispatcher("/WEB-INF/views/cart.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String sessionId = ControllerSupport.sessionId(req);
        try {
            String action = req.getParameter("action");
            if (action == null) {
                throw new ValidationException("Cart action is required");
            }
            switch (action) {
                case "add":
                    cartService.addToCart(sessionId,
                            Integer.parseInt(req.getParameter("bookId")),
                            ControllerSupport.parseIntOrDefault(req.getParameter("quantity"), 1));
                    break;
                case "update":
                    cartService.updateItemQuantity(sessionId,
                            Integer.parseInt(req.getParameter("bookId")),
                            Integer.parseInt(req.getParameter("quantity")));
                    break;
                case "remove":
                    cartService.removeItem(sessionId, Integer.parseInt(req.getParameter("bookId")));
                    break;
                case "clear":
                    cartService.clearCart(sessionId);
                    break;
                default:
                    throw new ValidationException("Unknown cart action: " + action);
            }
            req.getSession().setAttribute("message", "Cart updated.");
        } catch (InsufficientStockException | ResourceNotFoundException | ValidationException e) {
            req.getSession().setAttribute("error", e.getMessage());
        } catch (NumberFormatException e) {
            req.getSession().setAttribute("error", "Invalid book or quantity.");
        }
        resp.sendRedirect(req.getContextPath() + "/cart");
    }
}
