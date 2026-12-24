package com.bookstore.dao;

import com.bookstore.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class UserDAOTest {

    private UserDAO userDAO;

    @BeforeEach
    void setUp() throws Exception {
        DataSource ds = TestDatabaseHelper.createAndInitDataSource("bookstore_user_test2");
        userDAO = new UserDAO(ds);
    }

    private User sampleUser(String email) {
        return new User(0, "Ada Lovelace", email, "$2a$10$fakehashvalue", "USER");
    }

    @Test
    void saveAndFindByEmail_persistsUserWithGeneratedId() {
        User saved = userDAO.save(sampleUser("ada@example.com"));

        assertTrue(saved.getId() > 0);
        Optional<User> found = userDAO.findByEmail("ada@example.com");
        assertTrue(found.isPresent());
        assertEquals("Ada Lovelace", found.get().getName());
        assertEquals("$2a$10$fakehashvalue", found.get().getPasswordHash());
        assertEquals("USER", found.get().getRole());
        assertNotNull(found.get().getCreatedAt());
    }

    @Test
    void findByEmail_returnsEmptyWhenUnknown() {
        assertTrue(userDAO.findByEmail("ghost@example.com").isEmpty());
    }

    @Test
    void save_duplicateEmailRejected() {
        userDAO.save(sampleUser("ada@example.com"));

        assertThrows(IllegalStateException.class, () -> userDAO.save(sampleUser("ada@example.com")));
    }
}
