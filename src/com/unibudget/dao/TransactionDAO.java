package com.unibudget.dao;

import com.unibudget.model.Category;
import com.unibudget.model.Transaction;
import com.unibudget.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for student expense and income records in the TRANSACTION table.
 * Supports search, filtering, updates, soft delete via DeletionTime, restore, and aggregations.
 */
public class TransactionDAO {

    public Transaction create(Transaction transaction) throws SQLException {
        String query = "INSERT INTO `TRANSACTION` "
                + "(UserID, CategoryID, Title, Amount, TransactionDate, PaymentMethod, Notes) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, transaction.getUserId());
            statement.setInt(2, transaction.getCategoryId());
            statement.setString(3, transaction.getTitle());
            statement.setDouble(4, transaction.getAmount());
            statement.setDate(5, Date.valueOf(transaction.getTransactionDate()));
            statement.setString(6, transaction.getPaymentMethod());
            statement.setString(7, transaction.getNotes());
            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    transaction.setTransactionId(generatedKeys.getInt(1));
                }
            }
        }
        return transaction;
    }

    public boolean update(Transaction transaction) throws SQLException {
        String query = "UPDATE `TRANSACTION` "
                + "SET CategoryID = ?, Title = ?, Amount = ?, TransactionDate = ?, PaymentMethod = ?, Notes = ? "
                + "WHERE TransactionID = ? AND UserID = ? AND DeletionTime IS NULL";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, transaction.getCategoryId());
            statement.setString(2, transaction.getTitle());
            statement.setDouble(3, transaction.getAmount());
            statement.setDate(4, Date.valueOf(transaction.getTransactionDate()));
            statement.setString(5, transaction.getPaymentMethod());
            statement.setString(6, transaction.getNotes());
            statement.setInt(7, transaction.getTransactionId());
            statement.setInt(8, transaction.getUserId());
            return statement.executeUpdate() > 0;
        }
    }

    public boolean softDelete(int transactionId, int userId) throws SQLException {
        String query = "UPDATE `TRANSACTION` SET DeletionTime = NOW() "
                + "WHERE TransactionID = ? AND UserID = ? AND DeletionTime IS NULL";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, transactionId);
            statement.setInt(2, userId);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean restore(int transactionId, int userId) throws SQLException {
        String query = "UPDATE `TRANSACTION` SET DeletionTime = NULL "
                + "WHERE TransactionID = ? AND UserID = ? AND DeletionTime IS NOT NULL";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, transactionId);
            statement.setInt(2, userId);
            return statement.executeUpdate() > 0;
        }
    }

    public Transaction findById(int transactionId, int userId) throws SQLException {
        String query = "SELECT transactionRow.TransactionID, transactionRow.UserID, transactionRow.CategoryID, "
                + "categoryRow.CategoryName, categoryRow.CategoryType, transactionRow.Title, "
                + "transactionRow.Amount, transactionRow.TransactionDate, transactionRow.PaymentMethod, "
                + "transactionRow.Notes, transactionRow.CreationTime, transactionRow.DeletionTime "
                + "FROM `TRANSACTION` transactionRow "
                + "INNER JOIN `CATEGORY` categoryRow ON transactionRow.CategoryID = categoryRow.CategoryID "
                + "WHERE transactionRow.TransactionID = ? AND transactionRow.UserID = ?";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, transactionId);
            statement.setInt(2, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
            }
        }
        return null;
    }

    public List<Transaction> searchActive(
            int userId,
            String monthYear,
            String keyword,
            Integer categoryId,
            String categoryType) throws SQLException {
        return searchActive(userId, monthYear, keyword, categoryId, categoryType, null);
    }

    public List<Transaction> searchActive(
            int userId,
            String monthYear,
            String keyword,
            Integer categoryId,
            String categoryType,
            String paymentMethod) throws SQLException {
        StringBuilder queryBuilder = new StringBuilder();
        queryBuilder.append("SELECT transactionRow.TransactionID, transactionRow.UserID, ")
                .append("transactionRow.CategoryID, categoryRow.CategoryName, categoryRow.CategoryType, ")
                .append("transactionRow.Title, transactionRow.Amount, transactionRow.TransactionDate, ")
                .append("transactionRow.PaymentMethod, transactionRow.Notes, ")
                .append("transactionRow.CreationTime, transactionRow.DeletionTime ")
                .append("FROM `TRANSACTION` transactionRow ")
                .append("INNER JOIN `CATEGORY` categoryRow ON transactionRow.CategoryID = categoryRow.CategoryID ")
                .append("WHERE transactionRow.UserID = ? AND transactionRow.DeletionTime IS NULL ");

        List<Object> parameters = new ArrayList<>();
        parameters.add(userId);

        if (monthYear != null && !monthYear.isBlank()) {
            queryBuilder.append("AND DATE_FORMAT(transactionRow.TransactionDate, '%Y-%m') = ? ");
            parameters.add(monthYear.trim());
        }

        if (keyword != null && !keyword.isBlank()) {
            queryBuilder.append("AND (LOWER(transactionRow.Title) LIKE ? ")
                    .append("OR LOWER(COALESCE(transactionRow.Notes, '')) LIKE ? ")
                    .append("OR LOWER(categoryRow.CategoryName) LIKE ? ")
                    .append("OR LOWER(transactionRow.PaymentMethod) LIKE ?) ");
            String searchPattern = "%" + keyword.trim().toLowerCase() + "%";
            parameters.add(searchPattern);
            parameters.add(searchPattern);
            parameters.add(searchPattern);
            parameters.add(searchPattern);
        }

        if (categoryId != null && categoryId > 0) {
            queryBuilder.append("AND transactionRow.CategoryID = ? ");
            parameters.add(categoryId);
        }

        if (categoryType != null && !categoryType.isBlank() && !"ALL".equalsIgnoreCase(categoryType)) {
            queryBuilder.append("AND categoryRow.CategoryType = ? ");
            parameters.add(categoryType.trim().toUpperCase());
        }

        if (paymentMethod != null && !paymentMethod.isBlank() && !"ALL".equalsIgnoreCase(paymentMethod)) {
            queryBuilder.append("AND transactionRow.PaymentMethod = ? ");
            parameters.add(paymentMethod.trim());
        }

        queryBuilder.append("ORDER BY transactionRow.TransactionDate DESC, transactionRow.TransactionID DESC");

        List<Transaction> transactions = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(queryBuilder.toString())) {
            for (int parameterIndex = 0; parameterIndex < parameters.size(); parameterIndex++) {
                statement.setObject(parameterIndex + 1, parameters.get(parameterIndex));
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    transactions.add(mapRow(resultSet));
                }
            }
        }
        return transactions;
    }

    public List<Transaction> findDeletedByUser(int userId) throws SQLException {
        String query = "SELECT transactionRow.TransactionID, transactionRow.UserID, transactionRow.CategoryID, "
                + "categoryRow.CategoryName, categoryRow.CategoryType, transactionRow.Title, "
                + "transactionRow.Amount, transactionRow.TransactionDate, transactionRow.PaymentMethod, "
                + "transactionRow.Notes, transactionRow.CreationTime, transactionRow.DeletionTime "
                + "FROM `TRANSACTION` transactionRow "
                + "INNER JOIN `CATEGORY` categoryRow ON transactionRow.CategoryID = categoryRow.CategoryID "
                + "WHERE transactionRow.UserID = ? AND transactionRow.DeletionTime IS NOT NULL "
                + "ORDER BY transactionRow.DeletionTime DESC, transactionRow.TransactionID DESC";

        List<Transaction> deletedTransactions = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    deletedTransactions.add(mapRow(resultSet));
                }
            }
        }
        return deletedTransactions;
    }

    public double getTotalByTypeForMonth(int userId, String monthYear, String categoryType) throws SQLException {
        String query = "SELECT COALESCE(SUM(transactionRow.Amount), 0.0) AS TotalAmount "
                + "FROM `TRANSACTION` transactionRow "
                + "INNER JOIN `CATEGORY` categoryRow ON transactionRow.CategoryID = categoryRow.CategoryID "
                + "WHERE transactionRow.UserID = ? "
                + "AND transactionRow.DeletionTime IS NULL "
                + "AND DATE_FORMAT(transactionRow.TransactionDate, '%Y-%m') = ? "
                + "AND categoryRow.CategoryType = ?";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, userId);
            statement.setString(2, monthYear);
            statement.setString(3, categoryType);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getDouble("TotalAmount");
                }
            }
        }
        return 0.0;
    }

    public Map<String, Double> getExpenseTotalsByCategory(int userId, String monthYear) throws SQLException {
        String query = "SELECT categoryRow.CategoryName, COALESCE(SUM(transactionRow.Amount), 0.0) AS TotalSpent "
                + "FROM `TRANSACTION` transactionRow "
                + "INNER JOIN `CATEGORY` categoryRow ON transactionRow.CategoryID = categoryRow.CategoryID "
                + "WHERE transactionRow.UserID = ? "
                + "AND transactionRow.DeletionTime IS NULL "
                + "AND categoryRow.CategoryType = ? "
                + "AND DATE_FORMAT(transactionRow.TransactionDate, '%Y-%m') = ? "
                + "GROUP BY categoryRow.CategoryName "
                + "ORDER BY TotalSpent DESC";

        Map<String, Double> totalsByCategory = new LinkedHashMap<>();
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, userId);
            statement.setString(2, Category.TYPE_EXPENSE);
            statement.setString(3, monthYear);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    totalsByCategory.put(
                            resultSet.getString("CategoryName"),
                            resultSet.getDouble("TotalSpent"));
                }
            }
        }
        return totalsByCategory;
    }

    public Map<String, Double> getDailyExpenseTotalsForMonth(int userId, String monthYear) throws SQLException {
        String query = "SELECT DATE_FORMAT(transactionRow.TransactionDate, '%d %b') AS DayLabel, "
                + "transactionRow.TransactionDate AS RawDate, "
                + "COALESCE(SUM(transactionRow.Amount), 0.0) AS DailyTotal "
                + "FROM `TRANSACTION` transactionRow "
                + "INNER JOIN `CATEGORY` categoryRow ON transactionRow.CategoryID = categoryRow.CategoryID "
                + "WHERE transactionRow.UserID = ? "
                + "AND transactionRow.DeletionTime IS NULL "
                + "AND categoryRow.CategoryType = ? "
                + "AND DATE_FORMAT(transactionRow.TransactionDate, '%Y-%m') = ? "
                + "GROUP BY RawDate, DayLabel "
                + "ORDER BY RawDate ASC";

        Map<String, Double> dailyTotals = new LinkedHashMap<>();
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, userId);
            statement.setString(2, Category.TYPE_EXPENSE);
            statement.setString(3, monthYear);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    dailyTotals.put(
                            resultSet.getString("DayLabel"),
                            resultSet.getDouble("DailyTotal"));
                }
            }
        }
        return dailyTotals;
    }

    private Transaction mapRow(ResultSet resultSet) throws SQLException {
        Transaction transaction = new Transaction();
        transaction.setTransactionId(resultSet.getInt("TransactionID"));
        transaction.setUserId(resultSet.getInt("UserID"));
        transaction.setCategoryId(resultSet.getInt("CategoryID"));
        transaction.setCategoryName(resultSet.getString("CategoryName"));
        transaction.setCategoryType(resultSet.getString("CategoryType"));
        transaction.setTitle(resultSet.getString("Title"));
        transaction.setAmount(resultSet.getDouble("Amount"));

        Date transactionSqlDate = resultSet.getDate("TransactionDate");
        if (transactionSqlDate != null) {
            transaction.setTransactionDate(transactionSqlDate.toLocalDate());
        }

        transaction.setPaymentMethod(resultSet.getString("PaymentMethod"));
        transaction.setNotes(resultSet.getString("Notes"));

        Timestamp creationTimestamp = resultSet.getTimestamp("CreationTime");
        if (creationTimestamp != null) {
            transaction.setCreationTime(creationTimestamp.toLocalDateTime());
        }

        Timestamp deletionTimestamp = resultSet.getTimestamp("DeletionTime");
        if (deletionTimestamp != null) {
            transaction.setDeletionTime(deletionTimestamp.toLocalDateTime());
        }
        return transaction;
    }
}
