package com.bookstore.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import javax.servlet.FilterChain;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthFilterTest {

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private HttpSession session;

    @Mock
    private FilterChain chain;

    private AuthFilter filter;
    private StringWriter body;

    @BeforeEach
    void setUp() {
        filter = new AuthFilter();
        body = new StringWriter();
    }

    @Test
    void unauthenticatedPageRequest_redirectsToLogin() throws Exception {
        when(request.getSession(false)).thenReturn(null);
        when(request.getRequestURI()).thenReturn("/OnlineBookstore/checkout");
        when(request.getContextPath()).thenReturn("/OnlineBookstore");

        filter.doFilter(request, response, chain);

        verify(response).sendRedirect("/OnlineBookstore/login");
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void unauthenticatedApiRequest_returns401Json() throws Exception {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(null);
        when(request.getRequestURI()).thenReturn("/OnlineBookstore/api/orders");
        when(request.getContextPath()).thenReturn("/OnlineBookstore");
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        filter.doFilter(request, response, chain);

        verify(response).setStatus(401);
        assertTrue(body.toString().contains("Unauthorized"), body.toString());
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void authenticatedRequest_continuesChain() throws Exception {
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(new com.bookstore.model.User());
        when(request.getRequestURI()).thenReturn("/OnlineBookstore/checkout");

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(response, never()).sendRedirect(anyString());
    }
}
