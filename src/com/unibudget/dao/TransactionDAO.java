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
 * Data Access Object for student expense and income transactions.
 * Supports search, filtering, updates, soft delete, restore, and monthly aggregations.
 */
public class TransactionDAO {

    public Transaction create(Transaction transaction) throws SQLException {
        String query = "INSERT INTO transactions "
                + "(user_id, category_id, title, amount, transaction_date, payment_method, notes) "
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
        String query = "UPDATE transactions "
                + "SET category_id = ?, title = ?, amount = ?, transaction_date = ?, payment_method = ?, notes = ? "
                + "WHERE transaction_id = ? AND user_id = ? AND is_deleted = 0";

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
        String query = "UPDATE transactions SET is_deleted = 1, deleted_at = NOW() "
                + "WHERE transaction_id = ? AND user_id = ? AND is_deleted = 0";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, transactionId);
            statement.setInt(2, userId);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean restore(int transactionId, int userId) throws SQLException {
        String query = "UPDATE transactions SET is_deleted = 0, deleted_at = NULL "
                + "WHERE transaction_id = ? AND user_id = ? AND is_deleted = 1";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, transactionId);
            statement.setInt(2, userId);
            return statement.executeUpdate() > 0;
        }
    }

    public Transaction findById(int transactionId, int userId) throws SQLException {
        String query = "SELECT transaction_row.transaction_id, transaction_row.user_id, transaction_row.category_id, "
                + "category_row.category_name, category_row.category_type, transaction_row.title, "
                + "transaction_row.amount, transaction_row.transaction_date, transaction_row.payment_method, "
                + "transaction_row.notes, transaction_row.is_deleted, transaction_row.deleted_at, transaction_row.created_at "
                + "FROM transactions transaction_row "
                + "INNER JOIN categories category_row ON transaction_row.category_id = category_row.category_id "
                + "WHERE transaction_row.transaction_id = ? AND transaction_row.user_id = ?";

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
        StringBuilder queryBuilder = new StringBuilder();
        queryBuilder.append("SELECT transaction_row.transaction_id, transaction_row.user_id, ")
                .append("transaction_row.category_id, category_row.category_name, category_row.category_type, ")
                .append("transaction_row.title, transaction_row.amount, transaction_row.transaction_date, ")
                .append("transaction_row.payment_method, transaction_row.notes, transaction_row.is_deleted, ")
                .append("transaction_row.deleted_at, transaction_row.created_at ")
                .append("FROM transactions transaction_row ")
                .append("INNER JOIN categories category_row ON transaction_row.category_id = category_row.category_id ")
                .append("WHERE transaction_row.user_id = ? AND transaction_row.is_deleted = 0 ");

        List<Object> parameters = new ArrayList<>();
        parameters.add(userId);

        if (monthYear != null && !monthYear.isBlank()) {
            queryBuilder.append("AND DATE_FORMAT(transaction_row.transaction_date, '%Y-%m') = ? ");
            parameters.add(monthYear.trim());
        }

        if (keyword != null && !keyword.isBlank()) {
            queryBuilder.append("AND (LOWER(transaction_row.title) LIKE ? ")
                    .append("OR LOWER(COALESCE(transaction_row.notes, '')) LIKE ? ")
                    .append("OR LOWER(category_row.category_name) LIKE ? ")
                    .append("OR LOWER(transaction_row.payment_method) LIKE ?) ");
            String searchPattern = "%" + keyword.trim().toLowerCase() + "%";
            parameters.add(searchPattern);
            parameters.add(searchPattern);
            parameters.add(searchPattern);
            parameters.add(searchPattern);
        }

        if (categoryId != null && categoryId > 0) {
            queryBuilder.append("AND transaction_row.category_id = ? ");
            parameters.add(categoryId);
        }

        if (categoryType != null && !categoryType.isBlank() && !"ALL".equalsIgnoreCase(categoryType)) {
            queryBuilder.append("AND category_row.category_type = ? ");
            parameters.add(categoryType.trim().toUpperCase());
        }

        queryBuilder.append("ORDER BY transaction_row.transaction_date DESC, transaction_row.transaction_id DESC");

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
        String query = "SELECT transaction_row.transaction_id, transaction_row.user_id, transaction_row.category_id, "
                + "category_row.category_name, category_row.category_type, transaction_row.title, "
                + "transaction_row.amount, transaction_row.transaction_date, transaction_row.payment_method, "
                + "transaction_row.notes, transaction_row.is_deleted, transaction_row.deleted_at, transaction_row.created_at "
                + "FROM transactions transaction_row "
                + "INNER JOIN categories category_row ON transaction_row.category_id = category_row.category_id "
                + "WHERE transaction_row.user_id = ? AND transaction_row.is_deleted = 1 "
                + "ORDER BY transaction_row.deleted_at DESC, transaction_row.transaction_id DESC";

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
        String query = "SELECT COALESCE(SUM(transaction_row.amount), 0.0) AS total_amount "
                + "FROM transactions transaction_row "
                + "INNER JOIN categories category_row ON transaction_row.category_id = category_row.category_id "
                + "WHERE transaction_row.user_id = ? "
                + "AND transaction_row.is_deleted = 0 "
                + "AND DATE_FORMAT(transaction_row.transaction_date, '%Y-%m') = ? "
                + "AND category_row.category_type = ?";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, userId);
            statement.setString(2, monthYear);
            statement.setString(3, categoryType);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getDouble("total_amount");
                }
            }
        }
        return 0.0;
    }

    public Map<String, Double> getExpenseTotalsByCategory(int userId, String monthYear) throws SQLException {
        String query = "SELECT category_row.category_name, COALESCE(SUM(transaction_row.amount), 0.0) AS total_spent "
                + "FROM transactions transaction_row "
                + "INNER JOIN categories category_row ON transaction_row.category_id = category_row.category_id "
                + "WHERE transaction_row.user_id = ? "
                + "AND transaction_row.is_deleted = 0 "
                + "AND category_row.category_type = ? "
                + "AND DATE_FORMAT(transaction_row.transaction_date, '%Y-%m') = ? "
                + "GROUP BY category_row.category_name "
                + "ORDER BY total_spent DESC";

        Map<String, Double> totalsByCategory = new LinkedHashMap<>();
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, userId);
            statement.setString(2, Category.TYPE_EXPENSE);
            statement.setString(3, monthYear);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    totalsByCategory.put(
                            resultSet.getString("category_name"),
                            resultSet.getDouble("total_spent"));
                }
            }
        }
        return totalsByCategory;
    }

    private Transaction mapRow(ResultSet resultSet) throws SQLException {
        Transaction transaction = new Transaction();
        transaction.setTransactionId(resultSet.getInt("transaction_id"));
        transaction.setUserId(resultSet.getInt("user_id"));
        transaction.setCategoryId(resultSet.getInt("category_id"));
        transaction.setCategoryName(resultSet.getString("category_name"));
        transaction.setCategoryType(resultSet.getString("category_type"));
        transaction.setTitle(resultSet.getString("title"));
        transaction.setAmount(resultSet.getDouble("amount"));

        Date transactionSqlDate = resultSet.getDate("transaction_date");
        if (transactionSqlDate != null) {
            transaction.setTransactionDate(transactionSqlDate.toLocalDate());
        }

        transaction.setPaymentMethod(resultSet.getString("payment_method"));
        transaction.setNotes(resultSet.getString("notes"));
        transaction.setDeleted(resultSet.getInt("is_deleted") == 1);

        Timestamp deletedTimestamp = resultSet.getTimestamp("deleted_at");
        if (deletedTimestamp != null) {
            transaction.setDeletedAt(deletedTimestamp.toLocalDateTime());
        }

        Timestamp createdTimestamp = resultSet.getTimestamp("created_at");
        if (createdTimestamp != null) {
            transaction.setCreatedAt(createdTimestamp.toLocalDateTime());
        }
        return transaction;
    }
}
