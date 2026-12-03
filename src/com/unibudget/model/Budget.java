package com.unibudget.model;

import java.time.LocalDateTime;

/**
 * Represents a monthly spending limit assigned to an expense category.
 */
public class Budget {

    private int budgetId;
    private int userId;
    private int categoryId;
    private String categoryName;
    private String monthYear;
    private double monthlyLimit;
    private double spentAmount;
    private boolean deleted;
    private LocalDateTime deletedAt;

    public Budget() {
    }

    public int getBudgetId() {
        return budgetId;
    }

    public void setBudgetId(int budgetId) {
        this.budgetId = budgetId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getMonthYear() {
        return monthYear;
    }

    public void setMonthYear(String monthYear) {
        this.monthYear = monthYear;
    }

    public double getMonthlyLimit() {
        return monthlyLimit;
    }

    public void setMonthlyLimit(double monthlyLimit) {
        this.monthlyLimit = monthlyLimit;
    }

    public double getSpentAmount() {
        return spentAmount;
    }

    public void setSpentAmount(double spentAmount) {
        this.spentAmount = spentAmount;
    }

    public double getRemainingAmount() {
        return monthlyLimit - spentAmount;
    }

    public double getUsagePercentage() {
        if (monthlyLimit <= 0.0) {
            return 0.0;
        }
        return (spentAmount / monthlyLimit) * 100.0;
    }

    public String getAlertStatus() {
        double percentage = getUsagePercentage();
        if (percentage >= 100.0) {
            return "EXCEEDED";
        }
        if (percentage >= 80.0) {
            return "WARNING";
        }
        return "ON TRACK";
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}
