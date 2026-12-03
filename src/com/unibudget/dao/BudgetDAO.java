package com.unibudget.dao;

import com.unibudget.model.Budget;
import com.unibudget.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for monthly category budgets with live spending aggregation,
 * soft delete, and restore operations.
 */
public class BudgetDAO {

    public void saveOrReactivate(Budget budget) throws SQLException {
        String query = "INSERT INTO budgets (user_id, category_id, month_year, monthly_limit, is_deleted, deleted_at) "
                + "VALUES (?, ?, ?, ?, 0, NULL) "
                + "ON DUPLICATE KEY UPDATE monthly_limit = VALUES(monthly_limit), is_deleted = 0, deleted_at = NULL";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, budget.getUserId());
            statement.setInt(2, budget.getCategoryId());
            statement.setString(3, budget.getMonthYear());
            statement.setDouble(4, budget.getMonthlyLimit());
            statement.executeUpdate();
        }
    }

    public boolean updateMonthlyLimit(int budgetId, int userId, double newMonthlyLimit) throws SQLException {
        String query = "UPDATE budgets SET monthly_limit = ? "
                + "WHERE budget_id = ? AND user_id = ? AND is_deleted = 0";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setDouble(1, newMonthlyLimit);
            statement.setInt(2, budgetId);
            statement.setInt(3, userId);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean softDelete(int budgetId, int userId) throws SQLException {
        String query = "UPDATE budgets SET is_deleted = 1, deleted_at = NOW() "
                + "WHERE budget_id = ? AND user_id = ? AND is_deleted = 0";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, budgetId);
            statement.setInt(2, userId);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean restore(int budgetId, int userId) throws SQLException {
        String query = "UPDATE budgets SET is_deleted = 0, deleted_at = NULL "
                + "WHERE budget_id = ? AND user_id = ? AND is_deleted = 1";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, budgetId);
            statement.setInt(2, userId);
            return statement.executeUpdate() > 0;
        }
    }

    public List<Budget> findActiveWithSpendingByUserAndMonth(int userId, String monthYear) throws SQLException {
        String query = "SELECT budget_row.budget_id, budget_row.user_id, budget_row.category_id, "
                + "category_row.category_name, budget_row.month_year, budget_row.monthly_limit, "
                + "COALESCE(SUM(transaction_row.amount), 0.0) AS spent_amount, "
                + "budget_row.is_deleted, budget_row.deleted_at "
                + "FROM budgets budget_row "
                + "INNER JOIN categories category_row ON budget_row.category_id = category_row.category_id "
                + "LEFT JOIN transactions transaction_row "
                + "  ON transaction_row.user_id = budget_row.user_id "
                + "  AND transaction_row.category_id = budget_row.category_id "
                + "  AND transaction_row.is_deleted = 0 "
                + "  AND DATE_FORMAT(transaction_row.transaction_date, '%Y-%m') = budget_row.month_year "
                + "WHERE budget_row.user_id = ? "
                + "AND budget_row.month_year = ? "
                + "AND budget_row.is_deleted = 0 "
                + "GROUP BY budget_row.budget_id, budget_row.user_id, budget_row.category_id, "
                + "category_row.category_name, budget_row.month_year, budget_row.monthly_limit, "
                + "budget_row.is_deleted, budget_row.deleted_at "
                + "ORDER BY category_row.category_name ASC";

        List<Budget> budgets = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, userId);
            statement.setString(2, monthYear);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    budgets.add(mapRow(resultSet));
                }
            }
        }
        return budgets;
    }

    public List<Budget> findDeletedByUser(int userId) throws SQLException {
        String query = "SELECT budget_row.budget_id, budget_row.user_id, budget_row.category_id, "
                + "category_row.category_name, budget_row.month_year, budget_row.monthly_limit, "
                + "0.0 AS spent_amount, budget_row.is_deleted, budget_row.deleted_at "
                + "FROM budgets budget_row "
                + "INNER JOIN categories category_row ON budget_row.category_id = category_row.category_id "
                + "WHERE budget_row.user_id = ? AND budget_row.is_deleted = 1 "
                + "ORDER BY budget_row.deleted_at DESC, budget_row.budget_id DESC";

        List<Budget> deletedBudgets = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    deletedBudgets.add(mapRow(resultSet));
                }
            }
        }
        return deletedBudgets;
    }

    private Budget mapRow(ResultSet resultSet) throws SQLException {
        Budget budget = new Budget();
        budget.setBudgetId(resultSet.getInt("budget_id"));
        budget.setUserId(resultSet.getInt("user_id"));
        budget.setCategoryId(resultSet.getInt("category_id"));
        budget.setCategoryName(resultSet.getString("category_name"));
        budget.setMonthYear(resultSet.getString("month_year"));
        budget.setMonthlyLimit(resultSet.getDouble("monthly_limit"));
        budget.setSpentAmount(resultSet.getDouble("spent_amount"));
        budget.setDeleted(resultSet.getInt("is_deleted") == 1);

        Timestamp deletedTimestamp = resultSet.getTimestamp("deleted_at");
        if (deletedTimestamp != null) {
            budget.setDeletedAt(deletedTimestamp.toLocalDateTime());
        }
        return budget;
    }
}
