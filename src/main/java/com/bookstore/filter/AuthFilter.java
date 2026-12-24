package com.bookstore.filter;

import com.bookstore.api.JsonUtil;
import com.bookstore.model.User;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Protects checkout/order routes. HTML requests redirect to /login;
 * API requests receive a 401 JSON {@code ApiError}.
 */
@WebFilter({"/checkout", "/orders", "/api/orders/*"})
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        if (isAuthenticated(req)) {
            chain.doFilter(request, response);
            return;
        }

        if (isApiRequest(req)) {
            JsonUtil.writeError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized");
        } else {
            resp.sendRedirect(req.getContextPath() + "/login");
        }
    }

    private boolean isAuthenticated(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute("user") instanceof User;
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        String path = contextPath == null || contextPath.isEmpty()
                ? uri
                : uri.substring(Math.min(contextPath.length(), uri.length()));
        return path.startsWith("/api/");
    }
}
