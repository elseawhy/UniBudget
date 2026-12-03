package com.unibudget.controller;

import com.unibudget.dao.UserDAO;
import com.unibudget.model.User;
import com.unibudget.util.PasswordHasher;
import com.unibudget.util.ValidationException;
import java.sql.SQLException;

/**
 * Handles student login, registration, and allowance profile updates.
 */
public class AuthController {

    private final UserDAO userDAO;

    public AuthController() {
        this.userDAO = new UserDAO();
    }

    public User login(String username, String plainTextPassword) throws ValidationException, SQLException {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username is required.");
        }
        if (plainTextPassword == null || plainTextPassword.isBlank()) {
            throw new ValidationException("Password is required.");
        }

        User user = userDAO.findActiveByUsername(username.trim());
        if (user == null || !PasswordHasher.verifyPassword(plainTextPassword, user.getPasswordHash())) {
            return null;
        }
        return user;
    }

    public User register(
            String username,
            String plainTextPassword,
            String fullName,
            String studentId,
            double monthlyAllowance) throws ValidationException, SQLException {
        String cleanUsername = username == null ? "" : username.trim();
        String cleanFullName = fullName == null ? "" : fullName.trim();
        String cleanStudentId = studentId == null ? "" : studentId.trim();

        if (cleanUsername.length() < 3) {
            throw new ValidationException("Username must be at least 3 characters.");
        }
        if (plainTextPassword == null || plainTextPassword.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters.");
        }
        if (cleanFullName.isEmpty()) {
            throw new ValidationException("Full name is required.");
        }
        if (cleanStudentId.isEmpty()) {
            throw new ValidationException("Student ID is required.");
        }
        if (monthlyAllowance < 0.0) {
            throw new ValidationException("Monthly allowance cannot be negative.");
        }
        if (userDAO.existsByUsername(cleanUsername)) {
            throw new ValidationException("Username is already taken. Please choose another.");
        }

        User newUser = new User();
        newUser.setUsername(cleanUsername);
        newUser.setPasswordHash(PasswordHasher.hashPassword(plainTextPassword));
        newUser.setFullName(cleanFullName);
        newUser.setStudentId(cleanStudentId);
        newUser.setMonthlyAllowance(monthlyAllowance);
        return userDAO.create(newUser);
    }

    public boolean updateMonthlyAllowance(User currentUser, double newAllowance)
            throws ValidationException, SQLException {
        if (currentUser == null) {
            throw new ValidationException("No logged-in user.");
        }
        if (newAllowance < 0.0) {
            throw new ValidationException("Monthly allowance cannot be negative.");
        }
        boolean updated = userDAO.updateMonthlyAllowance(currentUser.getUserId(), newAllowance);
        if (updated) {
            currentUser.setMonthlyAllowance(newAllowance);
        }
        return updated;
    }
}
