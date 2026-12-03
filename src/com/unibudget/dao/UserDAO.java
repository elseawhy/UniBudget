package com.unibudget.dao;

import com.unibudget.model.User;
import com.unibudget.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;

/**
 * Data Access Object for student user accounts in the users table.
 */
public class UserDAO {

    public User findActiveByUsername(String username) throws SQLException {
        String query = "SELECT user_id, username, password_hash, full_name, student_id, "
                + "monthly_allowance, is_deleted, deleted_at, created_at "
                + "FROM users WHERE username = ? AND is_deleted = 0";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        }
        return null;
    }

    public User findById(int userId) throws SQLException {
        String query = "SELECT user_id, username, password_hash, full_name, student_id, "
                + "monthly_allowance, is_deleted, deleted_at, created_at "
                + "FROM users WHERE user_id = ? AND is_deleted = 0";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        }
        return null;
    }

    public boolean existsByUsername(String username) throws SQLException {
        String query = "SELECT 1 FROM users WHERE username = ?";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public User create(User user) throws SQLException {
        String query = "INSERT INTO users (username, password_hash, full_name, student_id, monthly_allowance) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, user.getUsername());
            statement.setString(2, user.getPasswordHash());
            statement.setString(3, user.getFullName());
            statement.setString(4, user.getStudentId());
            statement.setDouble(5, user.getMonthlyAllowance());
            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    user.setUserId(generatedKeys.getInt(1));
                }
            }
        }
        return user;
    }

    public boolean updateMonthlyAllowance(int userId, double newAllowance) throws SQLException {
        String query = "UPDATE users SET monthly_allowance = ? WHERE user_id = ? AND is_deleted = 0";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setDouble(1, newAllowance);
            statement.setInt(2, userId);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean softDelete(int userId) throws SQLException {
        String query = "UPDATE users SET is_deleted = 1, deleted_at = NOW() WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, userId);
            return statement.executeUpdate() > 0;
        }
    }

    private User mapRow(ResultSet resultSet) throws SQLException {
        User user = new User();
        user.setUserId(resultSet.getInt("user_id"));
        user.setUsername(resultSet.getString("username"));
        user.setPasswordHash(resultSet.getString("password_hash"));
        user.setFullName(resultSet.getString("full_name"));
        user.setStudentId(resultSet.getString("student_id"));
        user.setMonthlyAllowance(resultSet.getDouble("monthly_allowance"));
        user.setDeleted(resultSet.getInt("is_deleted") == 1);

        Timestamp deletedTimestamp = resultSet.getTimestamp("deleted_at");
        if (deletedTimestamp != null) {
            user.setDeletedAt(deletedTimestamp.toLocalDateTime());
        }

        Timestamp createdTimestamp = resultSet.getTimestamp("created_at");
        if (createdTimestamp != null) {
            user.setCreatedAt(createdTimestamp.toLocalDateTime());
        }
        return user;
    }
}
