package com.bookstore.dao;

import com.bookstore.config.DataSourceConfig;
import com.bookstore.exception.InsufficientStockException;
import com.bookstore.model.Order;
import com.bookstore.model.OrderItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for orders and order items.
 * Order placement runs in a single transaction: either every write
 * (stock decrement, order, order items, cart clear) commits, or the
 * whole transaction rolls back and nothing changes.
 */
public class OrderDAO {

    private static final Logger log = LoggerFactory.getLogger(OrderDAO.class);

    private final DataSource dataSource;

    public OrderDAO() {
        this(DataSourceConfig.getDataSource());
    }

    public OrderDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Atomically persists an order: decrements book stock, inserts the
     * order and its items, and clears the session cart — all in one
     * transaction that rolls back completely on any failure.
     */
    public Order createOrderAtomically(int userId, String sessionId,
                                       List<OrderItem> items, BigDecimal totalAmount) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (OrderItem item : items) {
                    decrementStock(conn, item);
                }

                Order order = insertOrder(conn, userId, totalAmount);
                for (OrderItem item : items) {
                    insertOrderItem(conn, order.getId(), item);
                    item.setOrderId(order.getId());
                }
                clearCart(conn, sessionId);

                conn.commit();
                log.info("Order {} committed: userId={} total={}", order.getId(), userId, totalAmount);
                order.setItems(new ArrayList<>(items));
                return order;
            } catch (RuntimeException | SQLException e) {
                rollbackQuietly(conn);
                log.warn("Order transaction rolled back for userId={}: {}", userId, e.toString());
                throw e instanceof InsufficientStockException
                        ? (InsufficientStockException) e
                        : new IllegalStateException("Failed to place order for userId=" + userId, e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to place order for userId=" + userId, e);
        }
    }

    public List<Order> findByUserId(int userId) {
        String sql = "SELECT id, user_id, total_amount, status, created_at FROM orders "
                + "WHERE user_id = ? ORDER BY id DESC";
        List<Order> orders = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Order order = mapRow(rs);
                    order.setItems(findItemsByOrderId(conn, order.getId()));
                    orders.add(order);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to fetch orders for userId=" + userId, e);
        }
        return orders;
    }

    private void decrementStock(Connection conn, OrderItem item) throws SQLException {
        String sql = "UPDATE books SET stock = stock - ? WHERE id = ? AND stock >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, item.getQuantity());
            ps.setInt(2, item.getBookId());
            ps.setInt(3, item.getQuantity());
            if (ps.executeUpdate() == 0) {
                throw new InsufficientStockException(
                        "Insufficient stock for book id: " + item.getBookId());
            }
        }
    }

    private Order insertOrder(Connection conn, int userId, BigDecimal totalAmount) throws SQLException {
        String sql = "INSERT INTO orders (user_id, total_amount, status) VALUES (?, ?, 'PLACED')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setBigDecimal(2, totalAmount);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                Order order = new Order();
                order.setUserId(userId);
                order.setTotalAmount(totalAmount);
                order.setStatus("PLACED");
                if (keys.next()) {
                    order.setId(keys.getInt(1));
                }
                return order;
            }
        }
    }

    private void insertOrderItem(Connection conn, int orderId, OrderItem item) throws SQLException {
        String sql = "INSERT INTO order_items (order_id, book_id, quantity, unit_price) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, orderId);
            ps.setInt(2, item.getBookId());
            ps.setInt(3, item.getQuantity());
            ps.setBigDecimal(4, item.getUnitPrice());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    item.setId(keys.getInt(1));
                }
            }
        }
    }

    private void clearCart(Connection conn, String sessionId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM cart_items WHERE session_id = ?")) {
            ps.setString(1, sessionId);
            ps.executeUpdate();
        }
    }

    private List<OrderItem> findItemsByOrderId(Connection conn, int orderId) throws SQLException {
        String sql = "SELECT oi.id, oi.order_id, oi.book_id, oi.quantity, oi.unit_price, b.title "
                + "FROM order_items oi JOIN books b ON b.id = oi.book_id "
                + "WHERE oi.order_id = ? ORDER BY oi.id ASC";
        List<OrderItem> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderItem item = new OrderItem();
                    item.setId(rs.getInt("id"));
                    item.setOrderId(rs.getInt("order_id"));
                    item.setBookId(rs.getInt("book_id"));
                    item.setQuantity(rs.getInt("quantity"));
                    item.setUnitPrice(rs.getBigDecimal("unit_price"));
                    item.setBookTitle(rs.getString("title"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    private void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException rollbackEx) {
            log.error("Rollback failed", rollbackEx);
        }
    }

    private Order mapRow(ResultSet rs) throws SQLException {
        Order order = new Order();
        order.setId(rs.getInt("id"));
        order.setUserId(rs.getInt("user_id"));
        order.setTotalAmount(rs.getBigDecimal("total_amount"));
        order.setStatus(rs.getString("status"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            order.setCreatedAt(ts.toLocalDateTime());
        }
        return order;
    }
}
