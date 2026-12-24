package com.bookstore.api;

import com.bookstore.dto.CartSummary;
import com.bookstore.exception.InsufficientStockException;
import com.bookstore.exception.ResourceNotFoundException;
import com.bookstore.model.CartItem;
import com.bookstore.service.CartService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CartApiServletTest {

    @Mock
    private CartService cartService;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;
    @Mock
    private HttpSession session;

    private CartApiServlet servlet;
    private StringWriter body;

    @BeforeEach
    void setUp() {
        servlet = new CartApiServlet(cartService);
        body = new StringWriter();
        when(request.getSession()).thenReturn(session);
        when(session.getId()).thenReturn("s1");
    }

    private CartSummary summary() {
        return new CartSummary(
                List.of(new CartItem(1, "Effective Java", new BigDecimal("19.99"), 3)),
                3, new BigDecimal("59.97"));
    }

    private ServletInputStream jsonStream(String json) {
        ByteArrayInputStream in = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
        return new ServletInputStream() {
            @Override public int read() { return in.read(); }
            @Override public boolean isFinished() { return in.available() == 0; }
            @Override public boolean isReady() { return true; }
            @Override public void setReadListener(javax.servlet.ReadListener l) { }
        };
    }

    @Test
    void getCart_returns200WithTotals() throws Exception {
        when(request.getPathInfo()).thenReturn(null);
        when(cartService.getCart("s1")).thenReturn(summary());
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        servlet.doGet(request, response);

        verify(response).setStatus(200);
        assertTrue(body.toString().contains("59.97"), body.toString());
        assertTrue(body.toString().contains("Effective Java"), body.toString());
    }

    @Test
    void postItem_returns201_and409WhenOutOfStock() throws Exception {
        when(request.getInputStream()).thenReturn(jsonStream("{\"bookId\":1,\"quantity\":2}"));
        when(cartService.getCart("s1")).thenReturn(summary());
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        servlet.doPost(request, response);

        verify(response).setStatus(201);
        verify(cartService).addToCart("s1", 1, 2);

        reset(response);
        body = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        when(request.getInputStream()).thenReturn(jsonStream("{\"bookId\":1,\"quantity\":99}"));
        doThrow(new InsufficientStockException("Only 3 copy/copies available"))
                .when(cartService).addToCart("s1", 1, 99);

        servlet.doPost(request, response);
        verify(response).setStatus(409);
    }

    @Test
    void patchItem_updatesQuantityAndReturns200() throws Exception {
        when(request.getPathInfo()).thenReturn("/1");
        when(request.getInputStream()).thenReturn(jsonStream("{\"quantity\":5}"));
        when(cartService.getCart("s1")).thenReturn(summary());
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        servlet.doPatch(request, response);

        verify(cartService).updateItemQuantity("s1", 1, 5);
        verify(response).setStatus(200);
    }

    @Test
    void deleteItem_returns204_or404WhenNotInCart() throws Exception {
        when(request.getPathInfo()).thenReturn("/1");

        servlet.doDelete(request, response);
        verify(response).setStatus(204);
        verify(cartService).removeItem("s1", 1);

        reset(response);
        when(request.getPathInfo()).thenReturn("/99");
        doThrow(new ResourceNotFoundException("Book is not in cart: 99"))
                .when(cartService).removeItem("s1", 99);
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        servlet.doDelete(request, response);
        verify(response).setStatus(404);
    }
}
