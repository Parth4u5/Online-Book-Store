package com.bookstore.api;

import com.bookstore.dao.BookDAO;
import com.bookstore.dao.CartDAO;
import com.bookstore.dao.OrderDAO;
import com.bookstore.exception.InsufficientStockException;
import com.bookstore.exception.ResourceNotFoundException;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.Order;
import com.bookstore.model.User;
import com.bookstore.service.CartService;
import com.bookstore.service.OrderService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/** REST endpoints for orders: /api/orders (login required, enforced by AuthFilter). */
@WebServlet("/api/orders")
public class OrderApiServlet extends HttpServlet {

    private OrderService orderService;

    public OrderApiServlet() {
    }

    OrderApiServlet(OrderService orderService) {
        this.orderService = orderService;
    }

    @Override
    public void init() {
        if (orderService == null) {
            CartService cartService = new CartService(new CartDAO(), new BookDAO());
            orderService = new OrderService(cartService, new OrderDAO());
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = currentUser(req);
        if (user == null) {
            JsonUtil.writeError(resp, 401, "Unauthorized");
            return;
        }
        JsonUtil.writeJson(resp, 200, orderService.getOrdersByUser(user.getId()));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = currentUser(req);
        if (user == null) {
            JsonUtil.writeError(resp, 401, "Unauthorized");
            return;
        }
        try {
            HttpSession session = req.getSession(false);
            String sessionId = session == null ? null : session.getId();
            Order placed = orderService.placeOrder(user.getId(), sessionId);
            JsonUtil.writeJson(resp, 201, placed);
        } catch (InsufficientStockException e) {
            JsonUtil.writeException(resp, 409, e.getMessage(), e);
        } catch (ResourceNotFoundException e) {
            JsonUtil.writeException(resp, 404, e.getMessage(), e);
        } catch (ValidationException e) {
            JsonUtil.writeException(resp, 400, e.getMessage(), e);
        }
    }

    private User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        Object user = session == null ? null : session.getAttribute("user");
        return user instanceof User ? (User) user : null;
    }
}
