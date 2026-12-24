package com.bookstore.controller;

import com.bookstore.dao.BookDAO;
import com.bookstore.dao.CartDAO;
import com.bookstore.dao.OrderDAO;
import com.bookstore.exception.InsufficientStockException;
import com.bookstore.exception.ResourceNotFoundException;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.User;
import com.bookstore.service.CartService;
import com.bookstore.service.OrderService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** GET/POST /checkout and GET /orders (protected by AuthFilter). */
@WebServlet({"/checkout", "/orders"})
public class CheckoutServlet extends HttpServlet {

    private OrderService orderService;
    private CartService cartService;

    public CheckoutServlet() {
    }

    CheckoutServlet(OrderService orderService, CartService cartService) {
        this.orderService = orderService;
        this.cartService = cartService;
    }

    @Override
    public void init() {
        if (orderService == null) {
            orderService = new OrderService(
                    new CartService(new CartDAO(), new BookDAO()), new OrderDAO());
        }
        if (cartService == null) {
            cartService = new CartService(new CartDAO(), new BookDAO());
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if ("/orders".equals(req.getServletPath())) {
            User user = ControllerSupport.currentUser(req);
            if (user != null) {
                req.setAttribute("orders", orderService.getOrdersByUser(user.getId()));
            }
            req.setAttribute("cartCount", ControllerSupport.cartCount(cartService, req));
            req.getRequestDispatcher("/WEB-INF/views/orders.jsp").forward(req, resp);
        } else {
            req.setAttribute("cart", cartService.getCart(ControllerSupport.sessionId(req)));
            req.setAttribute("cartCount", ControllerSupport.cartCount(cartService, req));
            req.getRequestDispatcher("/WEB-INF/views/checkout.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = ControllerSupport.currentUser(req);
        String context = req.getContextPath();
        if (!"/checkout".equals(req.getServletPath()) || user == null) {
            resp.sendRedirect(context + "/login");
            return;
        }
        try {
            orderService.placeOrder(user.getId(), ControllerSupport.sessionId(req));
            req.getSession().setAttribute("message", "Order placed successfully.");
            resp.sendRedirect(context + "/orders");
        } catch (InsufficientStockException | ResourceNotFoundException | ValidationException e) {
            req.getSession().setAttribute("error", e.getMessage());
            resp.sendRedirect(context + "/checkout");
        }
    }
}
