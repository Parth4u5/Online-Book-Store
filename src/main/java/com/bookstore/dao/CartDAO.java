package com.bookstore.dao;

import com.bookstore.config.DataSourceConfig;
import com.bookstore.model.CartItem;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for session-backed shopping cart items.
 */
public class CartDAO {

    private final DataSource dataSource;

    public CartDAO() {
        this(DataSourceConfig.getDataSource());
    }

    public CartDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<CartItem> findBySessionId(String sessionId) {
        String sql = "SELECT c.id, c.session_id, c.book_id, c.quantity, "
                + "b.title, b.author, b.price, b.stock "
                + "FROM cart_items c "
                + "JOIN books b ON c.book_id = b.id "
                + "WHERE c.session_id = ? "
                + "ORDER BY c.id ASC";

        List<CartItem> items = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to fetch cart for session=" + sessionId, e);
        }
        return items;
    }

    public Optional<CartItem> findItem(String sessionId, int bookId) {
        String sql = "SELECT c.id, c.session_id, c.book_id, c.quantity, "
                + "b.title, b.author, b.price, b.stock "
                + "FROM cart_items c "
                + "JOIN books b ON c.book_id = b.id "
                + "WHERE c.session_id = ? AND c.book_id = ?";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sessionId);
            ps.setInt(2, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to fetch cart item", e);
        }
    }

    public void addOrIncrement(String sessionId, int bookId, int quantityToAdd) {
        if (quantityToAdd <= 0) {
            throw new IllegalArgumentException("quantityToAdd must be positive");
        }

        String updateSql = "UPDATE cart_items SET quantity = quantity + ? WHERE session_id = ? AND book_id = ?";
        String insertSql = "INSERT INTO cart_items (session_id, book_id, quantity) VALUES (?, ?, ?)";

        try (Connection conn = dataSource.getConnection()) {
            try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {
                updatePs.setInt(1, quantityToAdd);
                updatePs.setString(2, sessionId);
                updatePs.setInt(3, bookId);
                int updated = updatePs.executeUpdate();
                if (updated > 0) {
                    return;
                }
            }

            try (PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
                insertPs.setString(1, sessionId);
                insertPs.setInt(2, bookId);
                insertPs.setInt(3, quantityToAdd);
                insertPs.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to add item to cart", e);
        }
    }

    public boolean updateQuantity(String sessionId, int bookId, int quantity) {
        if (quantity <= 0) {
            return removeItem(sessionId, bookId);
        }

        String sql = "UPDATE cart_items SET quantity = ? WHERE session_id = ? AND book_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setString(2, sessionId);
            ps.setInt(3, bookId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to update cart quantity", e);
        }
    }

    public boolean removeItem(String sessionId, int bookId) {
        String sql = "DELETE FROM cart_items WHERE session_id = ? AND book_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sessionId);
            ps.setInt(2, bookId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to remove item from cart", e);
        }
    }

    public void clearCart(String sessionId) {
        String sql = "DELETE FROM cart_items WHERE session_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sessionId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to clear cart", e);
        }
    }

    /**
     * Moves every cart row from an old session id to a new one (used when
     * the session id is regenerated at login). If the new session already
     * contains the same book, quantities are merged instead of failing
     * on the unique (session_id, book_id) constraint.
     */
    public void migrateSession(String oldSessionId, String newSessionId) {
        if (oldSessionId == null || oldSessionId.isBlank()
                || newSessionId == null || newSessionId.isBlank()
                || oldSessionId.equals(newSessionId)) {
            return;
        }
        List<CartItem> oldItems = findBySessionId(oldSessionId);
        try (Connection conn = dataSource.getConnection()) {
            for (CartItem item : oldItems) {
                moveOrMerge(conn, oldSessionId, newSessionId, item);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to migrate cart session", e);
        }
    }

    private void moveOrMerge(Connection conn, String oldSessionId, String newSessionId, CartItem item)
            throws SQLException {
        String moveSql = "UPDATE cart_items SET session_id = ? WHERE session_id = ? AND book_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(moveSql)) {
            ps.setString(1, newSessionId);
            ps.setString(2, oldSessionId);
            ps.setInt(3, item.getBookId());
            ps.executeUpdate();
        } catch (SQLException dup) {
            // New session already has this book: merge quantities, then drop the old row.
            String mergeSql = "UPDATE cart_items SET quantity = quantity + ? WHERE session_id = ? AND book_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(mergeSql)) {
                ps.setInt(1, item.getQuantity());
                ps.setString(2, newSessionId);
                ps.setInt(3, item.getBookId());
                ps.executeUpdate();
            }
            removeItemOn(conn, oldSessionId, item.getBookId());
        }
    }

    private void removeItemOn(Connection conn, String sessionId, int bookId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "DELETE FROM cart_items WHERE session_id = ? AND book_id = ?")) {
            ps.setString(1, sessionId);
            ps.setInt(2, bookId);
            ps.executeUpdate();
        }
    }

    public int countItems(String sessionId) {
        String sql = "SELECT COALESCE(SUM(quantity), 0) FROM cart_items WHERE session_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to count cart items", e);
        }
    }

    private CartItem mapRow(ResultSet rs) throws SQLException {
        CartItem item = new CartItem();
        item.setId(rs.getInt("id"));
        item.setSessionId(rs.getString("session_id"));
        item.setBookId(rs.getInt("book_id"));
        item.setQuantity(rs.getInt("quantity"));
        item.setBookTitle(rs.getString("title"));
        item.setBookAuthor(rs.getString("author"));
        item.setUnitPrice(rs.getBigDecimal("price"));
        item.setAvailableStock(rs.getInt("stock"));
        return item;
    }
}
