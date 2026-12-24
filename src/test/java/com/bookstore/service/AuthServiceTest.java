package com.bookstore.service;

import com.bookstore.dao.UserDAO;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mindrot.jbcrypt.BCrypt;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserDAO userDAO;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userDAO);
    }

    @Test
    void register_hashesPasswordAndSavesUser() {
        when(userDAO.findByEmail("ada@example.com")).thenReturn(Optional.empty());
        when(userDAO.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = authService.register("Ada", "  Ada@Example.COM ", "password123");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userDAO).save(captor.capture());
        User persisted = captor.getValue();
        assertEquals("ada@example.com", persisted.getEmail());
        assertNotEquals("password123", persisted.getPasswordHash());
        assertTrue(BCrypt.checkpw("password123", persisted.getPasswordHash()));
        assertSame(persisted, saved);
    }

    @Test
    void register_rejectsDuplicateEmail() {
        when(userDAO.findByEmail("ada@example.com")).thenReturn(Optional.of(new User()));

        assertThrows(ValidationException.class,
                () -> authService.register("Ada", "ada@example.com", "password123"));
        verify(userDAO, never()).save(any());
    }

    @Test
    void register_rejectsBlankNameInvalidEmailAndWeakPassword() {
        assertThrows(ValidationException.class,
                () -> authService.register(" ", "ada@example.com", "password123"));
        assertThrows(ValidationException.class,
                () -> authService.register("Ada", "not-an-email", "password123"));
        assertThrows(ValidationException.class,
                () -> authService.register("Ada", "ada@example.com", "short"));
        assertThrows(ValidationException.class,
                () -> authService.register("Ada", "ada@example.com", "  "));
        verifyNoInteractions(userDAO);
    }

    @Test
    void login_succeedsWithCorrectPassword() {
        User user = new User(7, "Ada", "ada@example.com",
                BCrypt.hashpw("password123", BCrypt.gensalt()), "USER");
        when(userDAO.findByEmail("ada@example.com")).thenReturn(Optional.of(user));

        User loggedIn = authService.login("ada@example.com", "password123");

        assertEquals(7, loggedIn.getId());
    }

    @Test
    void login_failsWithWrongPasswordOrUnknownEmail() {
        User user = new User(7, "Ada", "ada@example.com",
                BCrypt.hashpw("password123", BCrypt.gensalt()), "USER");
        when(userDAO.findByEmail("ada@example.com")).thenReturn(Optional.of(user));
        when(userDAO.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        assertThrows(ValidationException.class,
                () -> authService.login("ada@example.com", "wrong-password"));
        assertThrows(ValidationException.class,
                () -> authService.login("ghost@example.com", "password123"));
    }
}
