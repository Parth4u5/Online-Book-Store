package com.bookstore.api;

import com.bookstore.exception.InsufficientStockException;
import com.bookstore.model.Order;
import com.bookstore.model.User;
import com.bookstore.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderApiServletTest {

    @Mock
    private OrderService orderService;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @Mock
    private HttpSession session;

    private OrderApiServlet servlet;
    private StringWriter body;

    @BeforeEach
    void setUp() {
        servlet = new OrderApiServlet(orderService);
        body = new StringWriter();
        when(request.getSession(false)).thenReturn(session);
        when(session.getId()).thenReturn("s1");
    }

    private User loggedInUser() {
        return new User(7, "Ada", "ada@example.com", "hash", "USER");
    }

    @Test
    void getOrders_withoutLogin_returns401() throws Exception {
        when(session.getAttribute("user")).thenReturn(null);
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        servlet.doGet(request, response);

        verify(response).setStatus(401);
        assertTrue(body.toString().contains("Unauthorized"), body.toString());
    }

    @Test
    void getOrders_withLogin_returns200() throws Exception {
        Order order = new Order();
        order.setId(42);
        order.setUserId(7);
        order.setTotalAmount(new BigDecimal("69.97"));
        when(session.getAttribute("user")).thenReturn(loggedInUser());
        when(orderService.getOrdersByUser(7)).thenReturn(List.of(order));
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        servlet.doGet(request, response);

        verify(response).setStatus(200);
        assertTrue(body.toString().contains("69.97"), body.toString());
    }

    @Test
    void postOrder_returns201_and409WhenOutOfStock() throws Exception {
        Order placed = new Order();
        placed.setId(43);
        when(session.getAttribute("user")).thenReturn(loggedInUser());
        when(orderService.placeOrder(7, "s1")).thenReturn(placed);
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        servlet.doPost(request, response);
        verify(response).setStatus(201);

        reset(response);
        body = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        when(orderService.placeOrder(7, "s1")).thenThrow(new InsufficientStockException("Only 0 available"));

        servlet.doPost(request, response);
        verify(response).setStatus(409);
    }
}
