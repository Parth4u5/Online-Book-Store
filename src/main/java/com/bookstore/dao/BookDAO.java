package com.bookstore.dao;

import com.bookstore.config.DataSourceConfig;
import com.bookstore.model.Book;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for the books table.
 */
public class BookDAO {

    private final DataSource dataSource;

    public BookDAO() {
        this(DataSourceConfig.getDataSource());
    }

    public BookDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<Book> findAll() {
        return searchAndFilter(null, null, 100, 0);
    }

    public List<Book> searchAndFilter(String query, String category, int limit, int offset) {
        StringBuilder sql = new StringBuilder("SELECT id, title, author, category, price, stock, created_at FROM books WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilterClause(sql, params, query, category);
        sql.append(" ORDER BY id ASC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        List<Book> books = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParameters(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    books.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to query books", e);
        }
        return books;
    }

    /** Distinct category list for the filter dropdown, sorted alphabetically. */
    public List<String> findAllCategories() {
        String sql = "SELECT DISTINCT category FROM books ORDER BY category ASC";
        List<String> categories = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(rs.getString("category"));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to query book categories", e);
        }
        return categories;
    }

    public int count(String query, String category) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM books WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilterClause(sql, params, query, category);

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParameters(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to count books", e);
        }
    }

    public Optional<Book> findById(int id) {
        String sql = "SELECT id, title, author, category, price, stock, created_at FROM books WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to find book id=" + id, e);
        }
    }

    public Book save(Book book) {
        String sql = "INSERT INTO books (title, author, category, price, stock) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, book.getTitle());
            ps.setString(2, book.getAuthor());
            ps.setString(3, book.getCategory());
            ps.setBigDecimal(4, book.getPrice());
            ps.setInt(5, book.getStock());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    book.setId(keys.getInt(1));
                }
            }
            return book;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to save book: " + book.getTitle(), e);
        }
    }

    public boolean update(Book book) {
        String sql = "UPDATE books SET title = ?, author = ?, category = ?, price = ?, stock = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, book.getTitle());
            ps.setString(2, book.getAuthor());
            ps.setString(3, book.getCategory());
            ps.setBigDecimal(4, book.getPrice());
            ps.setInt(5, book.getStock());
            ps.setInt(6, book.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to update book id=" + book.getId(), e);
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM books WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to delete book id=" + id, e);
        }
    }

    private void appendFilterClause(StringBuilder sql, List<Object> params, String query, String category) {
        if (query != null && !query.isBlank()) {
            sql.append(" AND (LOWER(title) LIKE ? OR LOWER(author) LIKE ?)");
            String pattern = "%" + query.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
        }
        if (category != null && !category.isBlank()) {
            sql.append(" AND LOWER(category) = ?");
            params.add(category.trim().toLowerCase());
        }
    }

    private void bindParameters(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private Book mapRow(ResultSet rs) throws SQLException {
        Book book = new Book();
        book.setId(rs.getInt("id"));
        book.setTitle(rs.getString("title"));
        book.setAuthor(rs.getString("author"));
        book.setCategory(rs.getString("category"));
        book.setPrice(rs.getBigDecimal("price"));
        book.setStock(rs.getInt("stock"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            book.setCreatedAt(ts.toLocalDateTime());
        }
        return book;
    }
}
