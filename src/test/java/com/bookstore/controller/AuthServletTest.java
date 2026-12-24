package com.bookstore.controller;

import com.bookstore.exception.ValidationException;
import com.bookstore.model.User;
import com.bookstore.service.AuthService;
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

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServletTest {

    @Mock private AuthService authService;
    @Mock private com.bookstore.service.CartService cartService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private HttpSession session;
    @Mock private RequestDispatcher dispatcher;

    private AuthServlet servlet;

    @BeforeEach
    void setUp() {
        servlet = new AuthServlet(authService, cartService);
        when(request.getSession()).thenReturn(session);
        when(request.getSession(false)).thenReturn(session);
        when(request.getContextPath()).thenReturn("/OnlineBookstore");
        when(request.getRequestDispatcher(anyString())).thenReturn(dispatcher);
    }

    @Test
    void doPostLogin_success_storesUserInSessionAndRedirectsToBooks() throws Exception {
        User user = new User(7, "Ada", "ada@example.com", "hash", "USER");
        when(request.getServletPath()).thenReturn("/login");
        when(request.getParameter("email")).thenReturn("ada@example.com");
        when(request.getParameter("password")).thenReturn("password123");
        when(authService.login("ada@example.com", "password123")).thenReturn(user);
        when(session.getId()).thenReturn("old-session");
        when(request.changeSessionId()).thenReturn("new-session");

        servlet.doPost(request, response);

        verify(cartService).migrateCart("old-session", "new-session");
        verify(session).setAttribute("user", user);
        verify(response).sendRedirect("/OnlineBookstore/books");
    }

    @Test
    void doPostLogin_failure_forwardsBackWithError() throws Exception {
        when(request.getServletPath()).thenReturn("/login");
        when(request.getParameter("email")).thenReturn("ada@example.com");
        when(request.getParameter("password")).thenReturn("wrong");
        when(authService.login("ada@example.com", "wrong"))
                .thenThrow(new ValidationException("Invalid email or password"));

        servlet.doPost(request, response);

        verify(request).setAttribute("error", "Invalid email or password");
        verify(dispatcher).forward(request, response);
        verify(session, never()).setAttribute(eq("user"), any());
    }

    @Test
    void doPostLogout_invalidatesSessionAndRedirects() throws Exception {
        when(request.getServletPath()).thenReturn("/logout");

        servlet.doPost(request, response);

        verify(session).invalidate();
        verify(response).sendRedirect("/OnlineBookstore/books");
    }
}
