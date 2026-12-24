package com.bookstore.controller;

import com.bookstore.dto.CartSummary;
import com.bookstore.exception.InsufficientStockException;
import com.bookstore.model.Order;
import com.bookstore.model.User;
import com.bookstore.service.CartService;
import com.bookstore.service.OrderService;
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
import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CheckoutServletTest {

    @Mock private OrderService orderService;
    @Mock private CartService cartService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private HttpSession session;
    @Mock private RequestDispatcher dispatcher;

    private CheckoutServlet servlet;

    @BeforeEach
    void setUp() {
        servlet = new CheckoutServlet(orderService, cartService);
        User user = new User(7, "Ada", "ada@example.com", "hash", "USER");
        when(request.getSession()).thenReturn(session);
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(user);
        when(session.getId()).thenReturn("s1");
        when(request.getContextPath()).thenReturn("/OnlineBookstore");
        when(request.getRequestDispatcher(anyString())).thenReturn(dispatcher);
    }

    @Test
    void doGetCheckout_forwardsCartSummary() throws Exception {
        CartSummary summary = new CartSummary(List.of(), 0, BigDecimal.ZERO);
        when(request.getServletPath()).thenReturn("/checkout");
        when(cartService.getCart("s1")).thenReturn(summary);

        servlet.doGet(request, response);

        verify(request).setAttribute("cart", summary);
        verify(dispatcher).forward(request, response);
    }

    @Test
    void doPostCheckout_success_redirectsToOrders() throws Exception {
        when(request.getServletPath()).thenReturn("/checkout");
        when(orderService.placeOrder(7, "s1")).thenReturn(new Order());

        servlet.doPost(request, response);

        verify(response).sendRedirect("/OnlineBookstore/orders");
        verify(session).setAttribute(eq("message"), anyString());
    }

    @Test
    void doPostCheckout_insufficientStock_redirectsBackWithError() throws Exception {
        when(request.getServletPath()).thenReturn("/checkout");
        when(orderService.placeOrder(7, "s1"))
                .thenThrow(new InsufficientStockException("Only 1 available"));

        servlet.doPost(request, response);

        verify(response).sendRedirect("/OnlineBookstore/checkout");
        verify(session).setAttribute("error", "Only 1 available");
    }

    @Test
    void doGetOrders_forwardsOrderHistory() throws Exception {
        List<Order> orders = List.of(new Order());
        when(request.getServletPath()).thenReturn("/orders");
        when(orderService.getOrdersByUser(7)).thenReturn(orders);
        when(cartService.getCart("s1")).thenReturn(new CartSummary(List.of(), 3, BigDecimal.ZERO));

        servlet.doGet(request, response);

        verify(request).setAttribute("orders", orders);
        verify(dispatcher).forward(request, response);
    }
}
