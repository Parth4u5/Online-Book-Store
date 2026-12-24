package com.bookstore.controller;

import com.bookstore.dao.BookDAO;
import com.bookstore.dao.CartDAO;
import com.bookstore.dao.UserDAO;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.User;
import com.bookstore.service.AuthService;
import com.bookstore.service.CartService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/** GET/POST /login, GET/POST /register, POST /logout. */
@WebServlet({"/login", "/register", "/logout"})
public class AuthServlet extends HttpServlet {

    private AuthService authService;
    private CartService cartService;

    public AuthServlet() {
    }

    AuthServlet(AuthService authService) {
        this.authService = authService;
    }

    AuthServlet(AuthService authService, CartService cartService) {
        this.authService = authService;
        this.cartService = cartService;
    }

    @Override
    public void init() {
        if (authService == null) {
            authService = new AuthService(new UserDAO());
        }
        if (cartService == null) {
            cartService = new CartService(new CartDAO(), new BookDAO());
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/logout".equals(path)) {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if ("/login".equals(path) && ControllerSupport.currentUser(req) != null) {
            resp.sendRedirect(req.getContextPath() + "/books");
            return;
        }
        String view = "/register".equals(path) ? "register.jsp" : "login.jsp";
        req.getRequestDispatcher("/WEB-INF/views/" + view).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/logout".equals(path)) {
            HttpSession session = req.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            resp.sendRedirect(req.getContextPath() + "/books");
            return;
        }

        boolean isLogin = "/login".equals(path);
        try {
            User user = isLogin
                    ? authService.login(req.getParameter("email"), req.getParameter("password"))
                    : authService.register(req.getParameter("name"),
                            req.getParameter("email"), req.getParameter("password"));
            // Regenerate the session id on authentication (fixation protection),
            // then carry the anonymous cart over to the new session id.
            HttpSession session = req.getSession();
            String oldSessionId = session.getId();
            String newSessionId = req.changeSessionId();
            if (newSessionId == null) {
                newSessionId = session.getId();
            }
            session.setAttribute("user", user);
            if (cartService != null) {
                cartService.migrateCart(oldSessionId, newSessionId);
            }
            resp.sendRedirect(req.getContextPath() + "/books");
        } catch (ValidationException e) {
            req.setAttribute("error", e.getMessage());
            String view = isLogin ? "login.jsp" : "register.jsp";
            req.getRequestDispatcher("/WEB-INF/views/" + view).forward(req, resp);
        }
    }
}
