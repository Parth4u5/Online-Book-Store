package com.bookstore.controller;

import com.bookstore.model.User;
import com.bookstore.service.CartService;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/** Small shared helpers for the MVC controllers. */
final class ControllerSupport {

    private ControllerSupport() {
    }

    static String sessionId(HttpServletRequest request) {
        return request.getSession().getId();
    }

    static User currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object user = session == null ? null : session.getAttribute("user");
        return user instanceof User ? (User) user : null;
    }

    /** Cart badge count for the header; never breaks page rendering. */
    static int cartCount(CartService cartService, HttpServletRequest request) {
        try {
            return cartService.getCart(sessionId(request)).getTotalQuantity();
        } catch (RuntimeException e) {
            return 0;
        }
    }

    static int parseIntOrDefault(String value, int defaultValue) {
        try {
            return value == null ? defaultValue : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
