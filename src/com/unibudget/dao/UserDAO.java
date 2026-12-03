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
 * Data Access Object for student user accounts in the USER table.
 */
public class UserDAO {

    public User findActiveByUsername(String username) throws SQLException {
        String query = "SELECT UserID, Username, PasswordHash, FullName, StudentID, "
                + "MonthlyAllowance, CreationTime, DeletionTime "
                + "FROM `USER` WHERE Username = ? AND DeletionTime IS NULL";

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
        String query = "SELECT UserID, Username, PasswordHash, FullName, StudentID, "
                + "MonthlyAllowance, CreationTime, DeletionTime "
                + "FROM `USER` WHERE UserID = ? AND DeletionTime IS NULL";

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
        String query = "SELECT 1 FROM `USER` WHERE Username = ?";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public User create(User user) throws SQLException {
        String query = "INSERT INTO `USER` (Username, PasswordHash, FullName, StudentID, MonthlyAllowance) "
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
        String query = "UPDATE `USER` SET MonthlyAllowance = ? WHERE UserID = ? AND DeletionTime IS NULL";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setDouble(1, newAllowance);
            statement.setInt(2, userId);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean softDelete(int userId) throws SQLException {
        String query = "UPDATE `USER` SET DeletionTime = NOW() WHERE UserID = ? AND DeletionTime IS NULL";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, userId);
            return statement.executeUpdate() > 0;
        }
    }

    private User mapRow(ResultSet resultSet) throws SQLException {
        User user = new User();
        user.setUserId(resultSet.getInt("UserID"));
        user.setUsername(resultSet.getString("Username"));
        user.setPasswordHash(resultSet.getString("PasswordHash"));
        user.setFullName(resultSet.getString("FullName"));
        user.setStudentId(resultSet.getString("StudentID"));
        user.setMonthlyAllowance(resultSet.getDouble("MonthlyAllowance"));

        Timestamp creationTimestamp = resultSet.getTimestamp("CreationTime");
        if (creationTimestamp != null) {
            user.setCreationTime(creationTimestamp.toLocalDateTime());
        }

        Timestamp deletionTimestamp = resultSet.getTimestamp("DeletionTime");
        if (deletionTimestamp != null) {
            user.setDeletionTime(deletionTimestamp.toLocalDateTime());
        }
        return user;
    }
}
