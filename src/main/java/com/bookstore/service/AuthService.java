package com.bookstore.service;

import com.bookstore.dao.UserDAO;
import com.bookstore.exception.ValidationException;
import com.bookstore.model.User;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.regex.Pattern;

/** Registration and login logic. Passwords are only ever stored BCrypt-hashed. */
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserDAO userDAO;

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public User register(String name, String email, String rawPassword) {
        if (isBlank(name)) {
            throw new ValidationException("Name is required");
        }
        String normalizedEmail = normalizeEmail(email);
        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new ValidationException("A valid email address is required");
        }
        if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException(
                    "Password is required and must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (userDAO.findByEmail(normalizedEmail).isPresent()) {
            throw new ValidationException("An account with this email already exists");
        }

        User user = new User();
        user.setName(name.trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(BCrypt.hashpw(rawPassword, BCrypt.gensalt()));
        user.setRole("USER");

        User saved = userDAO.save(user);
        log.info("Registered user id={} email={}", saved.getId(), saved.getEmail());
        return saved;
    }

    public User login(String email, String rawPassword) {
        String normalizedEmail = normalizeEmail(email);
        if (normalizedEmail.isEmpty() || rawPassword == null || rawPassword.isBlank()) {
            throw new ValidationException("Invalid email or password");
        }
        User user = userDAO.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ValidationException("Invalid email or password"));
        if (!BCrypt.checkpw(rawPassword, user.getPasswordHash())) {
            throw new ValidationException("Invalid email or password");
        }
        log.info("User id={} logged in", user.getId());
        return user;
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
