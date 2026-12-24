package com.bookstore.controller;

import com.bookstore.dto.CartSummary;
import com.bookstore.exception.InsufficientStockException;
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
import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CartServletTest {

    @Mock private CartService cartService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private HttpSession session;
    @Mock private RequestDispatcher dispatcher;

    private CartServlet servlet;

    @BeforeEach
    void setUp() {
        servlet = new CartServlet(cartService);
        when(request.getSession()).thenReturn(session);
        when(session.getId()).thenReturn("s1");
        when(request.getContextPath()).thenReturn("/OnlineBookstore");
        when(request.getRequestDispatcher("/WEB-INF/views/cart.jsp")).thenReturn(dispatcher);
    }

    @Test
    void doGet_forwardsCartToView() throws Exception {
        CartSummary summary = new CartSummary(List.of(), 0, BigDecimal.ZERO);
        when(cartService.getCart("s1")).thenReturn(summary);

        servlet.doGet(request, response);

        verify(request).setAttribute("cart", summary);
        verify(request).setAttribute("cartCount", 0);
        verify(dispatcher).forward(request, response);
    }

    @Test
    void doPost_add_redirectsToCartWithoutForwarding() throws Exception {
        when(request.getParameter("action")).thenReturn("add");
        when(request.getParameter("bookId")).thenReturn("1");
        when(request.getParameter("quantity")).thenReturn("2");

        servlet.doPost(request, response);

        verify(cartService).addToCart("s1", 1, 2);
        verify(response).sendRedirect("/OnlineBookstore/cart");
        verify(dispatcher, never()).forward(any(), any());
    }

    @Test
    void doPost_addOutOfStock_flashesErrorAndRedirects() throws Exception {
        when(request.getParameter("action")).thenReturn("add");
        when(request.getParameter("bookId")).thenReturn("1");
        when(request.getParameter("quantity")).thenReturn("99");
        doThrow(new InsufficientStockException("Only 3 available"))
                .when(cartService).addToCart("s1", 1, 99);

        servlet.doPost(request, response);

        verify(session).setAttribute("error", "Only 3 available");
        verify(response).sendRedirect("/OnlineBookstore/cart");
    }

    @Test
    void doPost_invalidNumber_flashesErrorAndNeverTouchesService() throws Exception {
        when(request.getParameter("action")).thenReturn("add");
        when(request.getParameter("bookId")).thenReturn("abc");

        servlet.doPost(request, response);

        verify(session, never()).setAttribute(eq("message"), any());
        verify(session).setAttribute(eq("error"), anyString());
        verifyNoInteractions(cartService);
        verify(response).sendRedirect("/OnlineBookstore/cart");
    }
}
