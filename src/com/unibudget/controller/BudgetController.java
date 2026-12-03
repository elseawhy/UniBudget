package com.unibudget.controller;

import com.unibudget.dao.BudgetDAO;
import com.unibudget.dao.CategoryDAO;
import com.unibudget.model.Budget;
import com.unibudget.model.Category;
import com.unibudget.util.ValidationException;
import java.sql.SQLException;
import java.util.List;

/**
 * Coordinates validation and persistence for monthly category budgets.
 */
public class BudgetController {

    private final BudgetDAO budgetDAO;
    private final CategoryDAO categoryDAO;

    public BudgetController() {
        this.budgetDAO = new BudgetDAO();
        this.categoryDAO = new CategoryDAO();
    }

    public List<Category> getExpenseCategories() throws SQLException {
        return categoryDAO.findActiveByType(Category.TYPE_EXPENSE);
    }

    public List<Budget> getActiveBudgetsForMonth(int userId, String monthYear) throws SQLException {
        return budgetDAO.findActiveWithSpendingByUserAndMonth(userId, monthYear);
    }

    public void saveBudget(int userId, int categoryId, String monthYear, double monthlyLimit)
            throws ValidationException, SQLException {
        if (categoryId <= 0) {
            throw new ValidationException("Please select an expense category.");
        }
        if (monthYear == null || !monthYear.matches("\\d{4}-\\d{2}")) {
            throw new ValidationException("Month format must be YYYY-MM.");
        }
        if (monthlyLimit <= 0.0) {
            throw new ValidationException("Monthly budget limit must be greater than RM 0.00.");
        }

        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setCategoryId(categoryId);
        budget.setMonthYear(monthYear);
        budget.setMonthlyLimit(monthlyLimit);
        budgetDAO.saveOrReactivate(budget);
    }

    public boolean updateBudgetLimit(int budgetId, int userId, double newMonthlyLimit)
            throws ValidationException, SQLException {
        if (newMonthlyLimit <= 0.0) {
            throw new ValidationException("Monthly budget limit must be greater than RM 0.00.");
        }
        return budgetDAO.updateMonthlyLimit(budgetId, userId, newMonthlyLimit);
    }

    public boolean softDeleteBudget(int budgetId, int userId) throws SQLException {
        return budgetDAO.softDelete(budgetId, userId);
    }

    public boolean restoreBudget(int budgetId, int userId) throws SQLException {
        return budgetDAO.restore(budgetId, userId);
    }

    public List<Budget> getDeletedBudgets(int userId) throws SQLException {
        return budgetDAO.findDeletedByUser(userId);
    }
}
