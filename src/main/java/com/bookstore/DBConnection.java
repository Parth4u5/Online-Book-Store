package com.bookstore;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    // --- IMPORTANT ---
    // Update these with your MySQL username and password
    private static final String URL = "jdbc:mysql://localhost:3306/bookstore";
    private static final String USERNAME = "root";
    private static final String PASSWORD = "root"; // <-- CHANGE THIS

    public static Connection getConnection() {
        Connection connection = null;
        try {
            // 1. Load the driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            // 2. Get the connection
            connection = DriverManager.getConnection(URL, USERNAME, PASSWORD);
        } catch (ClassNotFoundException | SQLException e) {
            e.printStackTrace(); // Print the error
        }
        return connection;
    }
}