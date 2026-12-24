package com.bookstore.dao;

import com.bookstore.model.Order;
import com.bookstore.model.OrderItem;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.List;

/**
 * JDBC Data Access Object for orders and order items.
 *
 * <p>DEFERRED (DB phase): the transactional JDBC implementation
 * (atomic stock decrement, order + order_items insert, cart clear,
 * commit/rollback) is postponed per the current build order.
 * {@code OrderService} is developed against this API with a mocked
 * DAO; the real transaction bodies land in the DB phase together
 * with the H2 rollback-integrity tests.</p>
 */
public class OrderDAO {

    @SuppressWarnings("unused")
    private final DataSource dataSource;

    public OrderDAO() {
        this.dataSource = null;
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
        throw new UnsupportedOperationException(
                "OrderDAO.createOrderAtomically: DB implementation deferred (BUILDLIST Phase 4 DB tasks)");
    }

    public List<Order> findByUserId(int userId) {
        throw new UnsupportedOperationException(
                "OrderDAO.findByUserId: DB implementation deferred (BUILDLIST Phase 4 DB tasks)");
    }
}
