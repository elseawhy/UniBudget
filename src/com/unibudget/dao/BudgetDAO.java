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
 * Data Access Object for monthly category budgets in the BUDGET table
 * with live spending aggregation, soft delete via DeletionTime, and restore operations.
 */
public class BudgetDAO {

    public void saveOrReactivate(Budget budget) throws SQLException {
        String query = "INSERT INTO `BUDGET` (UserID, CategoryID, MonthYear, MonthlyLimit, DeletionTime) "
                + "VALUES (?, ?, ?, ?, NULL) "
                + "ON DUPLICATE KEY UPDATE MonthlyLimit = VALUES(MonthlyLimit), DeletionTime = NULL";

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
        String query = "UPDATE `BUDGET` SET MonthlyLimit = ? "
                + "WHERE BudgetID = ? AND UserID = ? AND DeletionTime IS NULL";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setDouble(1, newMonthlyLimit);
            statement.setInt(2, budgetId);
            statement.setInt(3, userId);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean softDelete(int budgetId, int userId) throws SQLException {
        String query = "UPDATE `BUDGET` SET DeletionTime = NOW() "
                + "WHERE BudgetID = ? AND UserID = ? AND DeletionTime IS NULL";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, budgetId);
            statement.setInt(2, userId);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean restore(int budgetId, int userId) throws SQLException {
        String query = "UPDATE `BUDGET` SET DeletionTime = NULL "
                + "WHERE BudgetID = ? AND UserID = ? AND DeletionTime IS NOT NULL";

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, budgetId);
            statement.setInt(2, userId);
            return statement.executeUpdate() > 0;
        }
    }

    public List<Budget> findActiveWithSpendingByUserAndMonth(int userId, String monthYear) throws SQLException {
        String query = "SELECT budgetRow.BudgetID, budgetRow.UserID, budgetRow.CategoryID, "
                + "categoryRow.CategoryName, budgetRow.MonthYear, budgetRow.MonthlyLimit, "
                + "COALESCE(SUM(transactionRow.Amount), 0.0) AS SpentAmount, "
                + "budgetRow.CreationTime, budgetRow.DeletionTime "
                + "FROM `BUDGET` budgetRow "
                + "INNER JOIN `CATEGORY` categoryRow ON budgetRow.CategoryID = categoryRow.CategoryID "
                + "LEFT JOIN `TRANSACTION` transactionRow "
                + "  ON transactionRow.UserID = budgetRow.UserID "
                + "  AND transactionRow.CategoryID = budgetRow.CategoryID "
                + "  AND transactionRow.DeletionTime IS NULL "
                + "  AND DATE_FORMAT(transactionRow.TransactionDate, '%Y-%m') = budgetRow.MonthYear "
                + "WHERE budgetRow.UserID = ? "
                + "AND budgetRow.MonthYear = ? "
                + "AND budgetRow.DeletionTime IS NULL "
                + "GROUP BY budgetRow.BudgetID, budgetRow.UserID, budgetRow.CategoryID, "
                + "categoryRow.CategoryName, budgetRow.MonthYear, budgetRow.MonthlyLimit, "
                + "budgetRow.CreationTime, budgetRow.DeletionTime "
                + "ORDER BY categoryRow.CategoryName ASC";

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
        String query = "SELECT budgetRow.BudgetID, budgetRow.UserID, budgetRow.CategoryID, "
                + "categoryRow.CategoryName, budgetRow.MonthYear, budgetRow.MonthlyLimit, "
                + "0.0 AS SpentAmount, budgetRow.CreationTime, budgetRow.DeletionTime "
                + "FROM `BUDGET` budgetRow "
                + "INNER JOIN `CATEGORY` categoryRow ON budgetRow.CategoryID = categoryRow.CategoryID "
                + "WHERE budgetRow.UserID = ? AND budgetRow.DeletionTime IS NOT NULL "
                + "ORDER BY budgetRow.DeletionTime DESC, budgetRow.BudgetID DESC";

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
        budget.setBudgetId(resultSet.getInt("BudgetID"));
        budget.setUserId(resultSet.getInt("UserID"));
        budget.setCategoryId(resultSet.getInt("CategoryID"));
        budget.setCategoryName(resultSet.getString("CategoryName"));
        budget.setMonthYear(resultSet.getString("MonthYear"));
        budget.setMonthlyLimit(resultSet.getDouble("MonthlyLimit"));
        budget.setSpentAmount(resultSet.getDouble("SpentAmount"));

        Timestamp creationTimestamp = resultSet.getTimestamp("CreationTime");
        if (creationTimestamp != null) {
            budget.setCreationTime(creationTimestamp.toLocalDateTime());
        }

        Timestamp deletionTimestamp = resultSet.getTimestamp("DeletionTime");
        if (deletionTimestamp != null) {
            budget.setDeletionTime(deletionTimestamp.toLocalDateTime());
        }
        return budget;
    }
}
