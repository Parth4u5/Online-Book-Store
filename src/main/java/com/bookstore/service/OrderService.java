package com.bookstore.service;

import com.bookstore.dao.OrderDAO;
import com.bookstore.dto.CartSummary;
import com.bookstore.exception.InsufficientStockException;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.CartItem;
import com.bookstore.model.Order;
import com.bookstore.model.OrderItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Checkout logic. All stock/order/cart writes happen inside the atomic
 * {@link OrderDAO#createOrderAtomically} transaction (DB phase); this
 * service validates first so an empty cart or out-of-stock item never
 * reaches the database.
 */
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final CartService cartService;
    private final OrderDAO orderDAO;

    public OrderService(CartService cartService, OrderDAO orderDAO) {
        this.cartService = cartService;
        this.orderDAO = orderDAO;
    }

    public Order placeOrder(int userId, String sessionId) {
        if (userId <= 0) {
            throw new ValidationException("A logged-in user is required to place an order");
        }
        if (sessionId == null || sessionId.isBlank()) {
            throw new ValidationException("Session is required to place an order");
        }

        CartSummary cart = cartService.getCart(sessionId);
        if (cart.isEmpty()) {
            throw new ValidationException("Your cart is empty");
        }
        for (CartItem item : cart.getItems()) {
            if (item.getQuantity() > item.getAvailableStock()) {
                throw new InsufficientStockException(
                        "Only " + item.getAvailableStock() + " copy/copies available for: " + item.getBookTitle());
            }
        }

        List<OrderItem> orderItems = cart.getItems().stream()
                .map(item -> {
                    OrderItem orderItem = new OrderItem(item.getBookId(), item.getQuantity(), item.getUnitPrice());
                    orderItem.setBookTitle(item.getBookTitle());
                    return orderItem;
                })
                .collect(Collectors.toList());

        Order placed = orderDAO.createOrderAtomically(userId, sessionId, orderItems, cart.getTotalAmount());
        log.info("Order placed: userId={} orderId={} total={}", userId, placed.getId(), placed.getTotalAmount());
        return placed;
    }

    public List<Order> getOrdersByUser(int userId) {
        if (userId <= 0) {
            throw new ValidationException("A logged-in user is required to view orders");
        }
        return orderDAO.findByUserId(userId);
    }
}
