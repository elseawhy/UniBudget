package com.unibudget.controller;

import com.unibudget.dao.BudgetDAO;
import com.unibudget.dao.CategoryDAO;
import com.unibudget.model.Budget;
import com.unibudget.model.Category;
import com.unibudget.util.ValidationException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    /**
     * Generates recommended monthly category budgets based on a student's monthly allowance
     * while reserving 5% as an emergency savings buffer.
     */
    public int autoSuggestBudgets(int userId, String monthYear, double monthlyAllowance)
            throws ValidationException, SQLException {
        if (monthlyAllowance <= 0.0) {
            throw new ValidationException("Set a positive Monthly Allowance before auto-suggesting budgets.");
        }

        Map<String, Double> recommendedRatios = new LinkedHashMap<>();
        recommendedRatios.put("Food & Dining", 0.35);
        recommendedRatios.put("Hostel & Utilities", 0.25);
        recommendedRatios.put("Transport", 0.10);
        recommendedRatios.put("Study Materials", 0.10);
        recommendedRatios.put("Entertainment", 0.05);
        recommendedRatios.put("Personal Care", 0.05);
        recommendedRatios.put("Subscriptions", 0.05);

        List<Category> expenseCategories = categoryDAO.findActiveByType(Category.TYPE_EXPENSE);
        int appliedCount = 0;

        for (Category category : expenseCategories) {
            Double ratio = recommendedRatios.get(category.getCategoryName());
            if (ratio != null) {
                double suggestedLimit = Math.round(monthlyAllowance * ratio * 100.0) / 100.0;
                if (suggestedLimit > 0.0) {
                    saveBudget(userId, category.getCategoryId(), monthYear, suggestedLimit);
                    appliedCount++;
                }
            }
        }
        return appliedCount;
    }
}
