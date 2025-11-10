<%@page import="java.sql.ResultSet"%>
<%@page import="java.sql.PreparedStatement"%>
<%@page import="java.sql.Connection"%>
<%@page import="com.bookstore.DBConnection"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="en">
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Your Shopping Cart</title>
        
        <link href="https://fonts.googleapis.com/css2?family=Lato:wght@400;700&display=swap" rel="stylesheet">
        
        <script>
            (function() {
                try {
                    const savedTheme = localStorage.getItem('theme');
                    if (savedTheme === 'dark') {
                        document.documentElement.setAttribute('data-theme', 'dark');
                    } else {
                        document.documentElement.setAttribute('data-theme', 'light');
                    }
                } catch (e) {
                    document.documentElement.setAttribute('data-theme', 'light');
                }
            })();
        </script>
        
        <style>
            /* Light Mode */
            :root {
                --bg-color: #f8f9fa;
                --card-bg: #ffffff;
                --text-color: #333;
                --title-color: #343a40;
                --border-color: #eee;
                --primary-color: #007bff;
                --primary-hover: #0056b3;
                --secondary-bg: #6c757d;
                --secondary-hover: #5a6268;
                --table-header-bg: #f4f4f4;
                --empty-text: #6c757d;
                --shadow-light: rgba(0, 0, 0, 0.05);
                --shadow-heavy: rgba(0, 0, 0, 0.1);
            }
            
            /* Dark Mode */
            [data-theme="dark"] {
                --bg-color: #121212;
                --card-bg: #1e1e1e;
                --text-color: #e0e0e0;
                --title-color: #ffffff;
                --border-color: #333;
                --primary-color: #9c27b0;
                --primary-hover: #7b1fa2;
                --secondary-bg: #4a4a4a;
                --secondary-hover: #5a5a5a;
                --table-header-bg: #333;
                --empty-text: #888;
                --shadow-light: rgba(0, 0, 0, 0.4);
                --shadow-heavy: rgba(0, 0, 0, 0.6);
            }
            
            body {
                font-family: 'Lato', sans-serif;
                background-color: var(--bg-color);
                color: var(--text-color);
                margin: 0;
                transition: background-color 0.3s ease, color 0.3s ease;
                animation: fadeIn 0.5s ease-in;
            }

            @keyframes fadeIn {
                from { opacity: 0; }
                to { opacity: 1; }
            }

            .container {
                max-width: 1200px;
                margin: 0 auto;
                padding: 20px;
            }

            .header {
                display: flex;
                flex-wrap: wrap;
                justify-content: space-between;
                align-items: center;
                border-bottom: 2px solid var(--border-color);
                padding-bottom: 15px;
                margin-bottom: 30px;
            }
            
            .header h1 {
                margin: 0 10px 0 0;
                color: var(--title-color);
            }
            
            .header-buttons {
                display: flex;
                align-items: center;
                gap: 15px;
            }

            /* Base button style */
            .btn {
                text-decoration: none;
                color: #ffffff;
                background-color: var(--primary-color);
                padding: 10px 18px;
                border-radius: 5px;
                font-weight: 700;
                transition: all 0.3s ease;
                border: none;
                cursor: pointer;
            }
            
            .btn:hover {
                background-color: var(--primary-hover);
                transform: translateY(-2px);
                box-shadow: 0 4px 12px var(--shadow-heavy);
            }
            
            /* Secondary button style */
            .btn-secondary {
                background-color: var(--secondary-bg);
            }
            
            .btn-secondary:hover {
                background-color: var(--secondary-hover);
            }
            
            .theme-toggle {
                background: var(--card-bg);
                color: var(--text-color);
                border: 1px solid var(--border-color);
                padding: 10px 15px;
                border-radius: 5px;
                cursor: pointer;
                font-weight: 700;
                transition: all 0.3s ease;
            }
            
            .theme-toggle:hover {
                background: var(--bg-color);
                box-shadow: 0 2px 8px var(--shadow-light);
            }

            /* Cart Table Styling */
            .cart-table {
                width: 100%;
                border-collapse: collapse;
                margin-top: 20px;
                background: var(--card-bg);
                border-radius: 8px;
                overflow: hidden; 
                box-shadow: 0 4px 12px var(--shadow-light);
            }

            .cart-table th, .cart-table td {
                padding: 15px 20px;
                border-bottom: 1px solid var(--border-color);
                text-align: left;
            }

            .cart-table th {
                background-color: var(--table-header-bg);
                font-weight: 700;
                color: var(--title-color);
            }
            
            .cart-table tr:last-child td {
                border-bottom: none;
            }

            /* Total section */
            .cart-summary {
                margin-top: 30px;
                padding: 20px;
                background: var(--card-bg);
                border-radius: 8px;
                box-shadow: 0 4px 12px var(--shadow-light);
                display: flex;
                justify-content: flex-end; 
                align-items: center;
            }
            
            .cart-total {
                font-size: 1.8em;
                font-weight: 700;
                color: var(--title-color);
            }

            .empty-cart {
                padding: 40px;
                text-align: center;
                font-size: 1.2em;
                color: var(--empty-text);
                background: var(--card-bg);
                border-radius: 8px;
                margin-top: 20px;
                box-shadow: 0 4px 12px var(--shadow-light);
            }
        </style>
    </head>
    <body>

        <div class="container">
            
            <header class="header">
                <h1>Your Shopping Cart</h1>
                <div class="header-buttons">
                    <a href="index.jsp" class="btn btn-secondary">Back to Store</a>
                    <button id="theme-toggle" class="theme-toggle">
                        Toggle Theme
                    </button>
                </div>
            </header>
            
            <%
                String sessionId = session.getId();
                Connection conn = DBConnection.getConnection();
                PreparedStatement ps = null;
                ResultSet rs = null;
                double total = 0;
                
                String sql = "SELECT b.title, b.price FROM books b " +
                             "JOIN cart_items c ON b.id = c.book_id " +
                             "WHERE c.session_id = ?";
                
                try {
                    ps = conn.prepareStatement(sql);
                    ps.setString(1, sessionId);
                    rs = ps.executeQuery();
            %>
            
            <table class="cart-table">
                <thead>
                    <tr>
                        <th>Title</th>
                        <th>Price</th>
                    </tr>
                </thead>
                <tbody>
                    <% 
                        while (rs.next()) {
                            String title = rs.getString("title");
                            double price = rs.getDouble("price");
                            total += price;
                    %>
                    <tr>
                        <td><%= title %></td>
                        <td>$<%= String.format("%.2f", price) %></td>
                    </tr>
                    <% 
                        } // End of loop
                    %>
                </tbody>
            </table>
            
            <%
                if (total == 0) {
                    out.println("<div class='empty-cart'>Your cart is empty.</div>");
                } else {
            %>
            
            <div class="cart-summary">
                <div class="cart-total">
                    Total: $<%= String.format("%.2f", total) %>
                </div>
            </div>
            
            <%
                } // End of else
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                if (rs != null) rs.close();
                if (ps != null) ps.close();
                if (conn != null) conn.close();
            }
        %>
        
        </div> <script>
            const toggleButton = document.getElementById('theme-toggle');
            toggleButton.addEventListener('click', () => {
                let currentTheme = document.documentElement.getAttribute('data-theme');
                let newTheme = currentTheme === 'dark' ? 'light' : 'dark';
                document.documentElement.setAttribute('data-theme', newTheme);
                localStorage.setItem('theme', newTheme);
            });
        </script>
        
    </body>
</html>