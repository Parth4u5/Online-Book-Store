package com.bookstore.dao;

import com.bookstore.model.User;

import javax.sql.DataSource;
import java.util.Optional;

/**
 * JDBC Data Access Object for the users table.
 *
 * <p>DEFERRED (DB phase): the JDBC implementation is postponed per the
 * current build order. {@code AuthService} is developed against this API
 * with a mocked DAO; the real {@code PreparedStatement} bodies land in
 * the DB phase together with the H2 integration tests.</p>
 */
public class UserDAO {

    @SuppressWarnings("unused")
    private final DataSource dataSource;

    public UserDAO() {
        this.dataSource = null;
    }

    public UserDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public User save(User user) {
        throw new UnsupportedOperationException(
                "UserDAO.save: DB implementation deferred (BUILDLIST Phase 3 DB tasks)");
    }

    public Optional<User> findByEmail(String email) {
        throw new UnsupportedOperationException(
                "UserDAO.findByEmail: DB implementation deferred (BUILDLIST Phase 3 DB tasks)");
    }
}
