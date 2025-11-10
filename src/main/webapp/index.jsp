<%@page import="java.sql.ResultSet"%>
<%@page import="java.sql.Statement"%>
<%@page import="java.sql.Connection"%>
<%@page import="com.bookstore.DBConnection"%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="en">
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>My Online Bookstore</title>
        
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
                    // In case localStorage is disabled
                    document.documentElement.setAttribute('data-theme', 'light');
                }
            })();
        </script>
        
        <style>
            /* Light Mode Variables (default) */
            :root {
                --bg-color: #f8f9fa;
                --card-bg: #ffffff;
                --text-color: #333;
                --title-color: #343a40;
                --border-color: #eee;
                --primary-color: #007bff;
                --primary-hover: #0056b3;
                --price-color: #007bff;
                --shadow-light: rgba(0, 0, 0, 0.05);
                --shadow-heavy: rgba(0, 0, 0, 0.1);
            }
            
            /* Dark Mode Variables */
            [data-theme="dark"] {
                --bg-color: #121212;
                --card-bg: #1e1e1e;
                --text-color: #e0e0e0;
                --title-color: #ffffff;
                --border-color: #333;
                --primary-color: #9c27b0;
                --primary-hover: #7b1fa2;
                --price-color: #bb86fc;
                --shadow-light: rgba(0, 0, 0, 0.4);
                --shadow-heavy: rgba(0, 0, 0, 0.6);
            }
            
            /* Basic setup */
            body {
                font-family: 'Lato', sans-serif;
                background-color: var(--bg-color); /* Use variable */
                color: var(--text-color); /* Use variable */
                margin: 0;
                /* Add transition for smooth theme changes */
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
                border-bottom: 2px solid var(--border-color); /* Use variable */
                padding-bottom: 15px;
                margin-bottom: 30px;
            }
            
            .header h1 {
                margin: 0 10px 0 0;
                color: var(--title-color); /* Use variable */
            }
            
            /* NEW: Container for the buttons */
            .header-buttons {
                display: flex;
                align-items: center;
                gap: 15px;
            }

            /* Base button style */
            .btn {
                text-decoration: none;
                color: #ffffff;
                background-color: var(--primary-color); /* Use variable */
                padding: 10px 18px;
                border-radius: 5px;
                font-weight: 700;
                transition: all 0.3s ease;
                border: none;
                cursor: pointer;
            }
            
            .btn:hover {
                background-color: var(--primary-hover); /* Use variable */
                transform: translateY(-2px);
                box-shadow: 0 4px 12px var(--shadow-heavy); /* Use variable */
            }
            
            /* NEW: Theme Toggle Button Style */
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
            
            /* Responsive book grid */
            .book-grid {
                display: grid;
                grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
                gap: 25px;
            }

            /* Book card styling */
            .book-card {
                background: var(--card-bg); /* Use variable */
                border-radius: 8px;
                box-shadow: 0 4px 12px var(--shadow-light); /* Use variable */
                padding: 25px;
                display: flex;
                flex-direction: column;
                justify-content: space-between;
                transition: all 0.3s ease;
            }
            
            .book-card:hover {
                transform: translateY(-5px);
                box-shadow: 0 8px 20px var(--shadow-heavy); /* Use variable */
            }

            .book-card h3 {
                margin-top: 0;
                color: var(--title-color); /* Use variable */
            }

            .book-card .price {
                font-size: 1.2em;
                font-weight: 700;
                color: var(--price-color); /* Use variable */
                margin: 15px 0;
            }
        </style>
    </head>
    <body>

        <div class="container">
            
            <header class="header">
                <h1>The Mini Bookstore</h1>
                
                <div class="header-buttons">
                    <a href="Cart.jsp" class="btn">View Your Cart</a>
                    <button id="theme-toggle" class="theme-toggle">
                        Toggle Theme
                    </button>
                </div>
            </header>
            
            <div class="book-grid">
                <%
                    Connection conn = DBConnection.getConnection();
                    Statement stmt = null;
                    ResultSet rs = null;
                    try {
                        stmt = conn.createStatement();
                        String sql = "SELECT * FROM books";
                        rs = stmt.executeQuery(sql);
                        while (rs.next()) {
                            int bookId = rs.getInt("id");
                            String title = rs.getString("title");
                            double price = rs.getDouble("price");
                %>
                
                <div class="book-card">
                    <div>
                        <h3><%= title %></h3>
                        <p class="price">$<%= String.format("%.2f", price) %></p>
                    </div>
                    <a href="CartServlet?book_id=<%= bookId %>" class="btn">Add to Cart</a>
                </div>

                <%
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    } finally {
                        if (rs != null) rs.close();
                        if (stmt != null) stmt.close();
                        if (conn != null) conn.close();
                    }
                %>
            
            </div> </div> <script>
            // Find the toggle button
            const toggleButton = document.getElementById('theme-toggle');

            // Add a click listener
            toggleButton.addEventListener('click', () => {
                // Get the current theme from the <html> tag
                let currentTheme = document.documentElement.getAttribute('data-theme');
                
                // Switch the theme
                let newTheme = currentTheme === 'dark' ? 'light' : 'dark';
                
                // Set the new theme on the <html> tag
                document.documentElement.setAttribute('data-theme', newTheme);
                
                // Save the new theme to localStorage
                localStorage.setItem('theme', newTheme);
            });
        </script>
        
    </body>
</html>