package com.bookstore;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

@WebServlet(name = "CartServlet", urlPatterns = {"/CartServlet"})
public class CartServlet extends HttpServlet {

    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // 1. Get the book_id from the link
        int bookId = Integer.parseInt(request.getParameter("book_id"));
        
        // 2. Get the current user's unique session ID
        HttpSession session = request.getSession();
        String sessionId = session.getId();
        
        Connection conn = null;
        PreparedStatement ps = null;

        try {
            // 3. Get our database connection
            conn = DBConnection.getConnection();
            
            // 4. Create an INSERT query to add this item to the cart table
            String sql = "INSERT INTO cart_items (session_id, book_id) VALUES (?, ?)";
            
            ps = conn.prepareStatement(sql);
            ps.setString(1, sessionId);
            ps.setInt(2, bookId);
            
            // 5. Execute the query
            ps.executeUpdate();
            
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // 6. Always close connections
            try { if (ps != null) ps.close(); } catch (Exception e) {}
            try { if (conn != null) conn.close(); } catch (Exception e) {}
        }
        
        // 7. Send the user to the cart.jsp page
        response.sendRedirect("Cart.jsp");
    }
}