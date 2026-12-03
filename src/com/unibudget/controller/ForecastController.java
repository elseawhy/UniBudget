package com.unibudget.controller;

import com.unibudget.dao.BudgetDAO;
import com.unibudget.dao.TransactionDAO;
import com.unibudget.model.Budget;
import com.unibudget.model.Category;
import com.unibudget.model.ForecastSummary;
import com.unibudget.model.User;
import com.unibudget.util.CurrencyFormatter;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Calculation and Smart Allowance Forecaster module.
 * Computes daily safe-to-spend allowance, predicts "Broke Date" or end-of-month savings,
 * scores budget health (0-100), and produces overspending alerts and recommendations.
 */
public class ForecastController {

    private final TransactionDAO transactionDAO;
    private final BudgetDAO budgetDAO;

    public ForecastController() {
        this.transactionDAO = new TransactionDAO();
        this.budgetDAO = new BudgetDAO();
    }

    public ForecastSummary generateMonthlyForecast(User user, String monthYear) throws SQLException {
        YearMonth targetMonth = YearMonth.parse(monthYear);
        LocalDate today = LocalDate.now();
        YearMonth currentMonth = YearMonth.from(today);

        int daysInMonth = targetMonth.lengthOfMonth();
        int elapsedDays;
        int remainingDays;

        if (targetMonth.equals(currentMonth)) {
            elapsedDays = Math.max(1, today.getDayOfMonth());
            remainingDays = Math.max(0, daysInMonth - today.getDayOfMonth());
        } else if (targetMonth.isBefore(currentMonth)) {
            elapsedDays = daysInMonth;
            remainingDays = 0;
        } else {
            elapsedDays = 1;
            remainingDays = daysInMonth;
        }

        double monthlyAllowance = user.getMonthlyAllowance();
        double extraIncome = transactionDAO.getTotalByTypeForMonth(user.getUserId(), monthYear, Category.TYPE_INCOME);
        double totalExpenses = transactionDAO.getTotalByTypeForMonth(user.getUserId(), monthYear, Category.TYPE_EXPENSE);
        double totalAvailableFunds = monthlyAllowance + extraIncome;
        double remainingBalance = totalAvailableFunds - totalExpenses;

        double averageDailySpend = totalExpenses / elapsedDays;
        double dailySafeToSpend = remainingBalance <= 0.0
                ? 0.0
                : remainingBalance / Math.max(1, remainingDays + (targetMonth.equals(currentMonth) ? 1 : 0));

        double projectedMonthlySpend = averageDailySpend * daysInMonth;
        double projectedEndOfMonthBalance = totalAvailableFunds - projectedMonthlySpend;

        LocalDate predictedBrokeDate = calculatePredictedBrokeDate(
                targetMonth,
                today,
                daysInMonth,
                totalAvailableFunds,
                remainingBalance,
                averageDailySpend,
                projectedEndOfMonthBalance);

        List<Budget> activeBudgets = budgetDAO.findActiveWithSpendingByUserAndMonth(user.getUserId(), monthYear);
        Map<String, Double> categoryTotals = transactionDAO.getExpenseTotalsByCategory(user.getUserId(), monthYear);

        int budgetHealthScore = calculateBudgetHealthScore(
                totalAvailableFunds,
                projectedMonthlySpend,
                remainingBalance,
                activeBudgets);
        String healthStatusLabel = resolveHealthStatusLabel(budgetHealthScore);

        List<String> alerts = buildAlerts(predictedBrokeDate, remainingBalance, activeBudgets);
        List<String> recommendations = buildRecommendations(
                dailySafeToSpend,
                averageDailySpend,
                projectedEndOfMonthBalance,
                predictedBrokeDate,
                categoryTotals,
                activeBudgets);

        ForecastSummary summary = new ForecastSummary();
        summary.setMonthYear(monthYear);
        summary.setMonthlyAllowance(monthlyAllowance);
        summary.setExtraIncome(extraIncome);
        summary.setTotalAvailableFunds(totalAvailableFunds);
        summary.setTotalExpenses(totalExpenses);
        summary.setRemainingBalance(remainingBalance);
        summary.setDaysInMonth(daysInMonth);
        summary.setElapsedDays(elapsedDays);
        summary.setRemainingDays(remainingDays);
        summary.setAverageDailySpend(averageDailySpend);
        summary.setDailySafeToSpend(dailySafeToSpend);
        summary.setProjectedMonthlySpend(projectedMonthlySpend);
        summary.setProjectedEndOfMonthBalance(projectedEndOfMonthBalance);
        summary.setPredictedBrokeDate(predictedBrokeDate);
        summary.setBudgetHealthScore(budgetHealthScore);
        summary.setHealthStatusLabel(healthStatusLabel);
        summary.setAlerts(alerts);
        summary.setRecommendations(recommendations);
        summary.setTopExpenseCategories(extractTopCategories(categoryTotals, 3));
        return summary;
    }

    private Map<String, Double> extractTopCategories(Map<String, Double> categoryTotals, int maxCount) {
        Map<String, Double> topCategories = new LinkedHashMap<>();
        int added = 0;
        for (Map.Entry<String, Double> entry : categoryTotals.entrySet()) {
            if (added >= maxCount) {
                break;
            }
            topCategories.put(entry.getKey(), entry.getValue());
            added++;
        }
        return topCategories;
    }

    private LocalDate calculatePredictedBrokeDate(
            YearMonth targetMonth,
            LocalDate today,
            int daysInMonth,
            double totalAvailableFunds,
            double remainingBalance,
            double averageDailySpend,
            double projectedEndOfMonthBalance) {
        if (remainingBalance <= 0.0) {
            return YearMonth.from(today).equals(targetMonth) ? today : targetMonth.atEndOfMonth();
        }
        if (averageDailySpend <= 0.0 || projectedEndOfMonthBalance >= 0.0) {
            return null;
        }
        int estimatedDaysUntilDepleted = (int) Math.floor(totalAvailableFunds / averageDailySpend);
        int clampedDayOfMonth = Math.max(1, Math.min(daysInMonth, estimatedDaysUntilDepleted));
        return targetMonth.atDay(clampedDayOfMonth);
    }

    private int calculateBudgetHealthScore(
            double totalAvailableFunds,
            double projectedMonthlySpend,
            double remainingBalance,
            List<Budget> activeBudgets) {
        if (totalAvailableFunds <= 0.0 || remainingBalance <= 0.0) {
            return 10;
        }

        double score = 100.0;
        double projectedRatio = projectedMonthlySpend / totalAvailableFunds;

        if (projectedRatio > 1.0) {
            double overspendPenalty = Math.min(55.0, (projectedRatio - 1.0) * 90.0);
            score -= overspendPenalty;
        } else if (projectedRatio > 0.85) {
            double highBurnPenalty = ((projectedRatio - 0.85) / 0.15) * 15.0;
            score -= highBurnPenalty;
        }

        for (Budget budget : activeBudgets) {
            String status = budget.getAlertStatus();
            if ("EXCEEDED".equals(status)) {
                score -= 12.0;
            } else if ("WARNING".equals(status)) {
                score -= 6.0;
            }
        }

        return (int) Math.round(Math.max(0.0, Math.min(100.0, score)));
    }

    private String resolveHealthStatusLabel(int budgetHealthScore) {
        if (budgetHealthScore >= 80) {
            return "Excellent";
        }
        if (budgetHealthScore >= 60) {
            return "Healthy";
        }
        if (budgetHealthScore >= 40) {
            return "Caution";
        }
        return "At Risk";
    }

    private List<String> buildAlerts(
            LocalDate predictedBrokeDate,
            double remainingBalance,
            List<Budget> activeBudgets) {
        List<String> alerts = new ArrayList<>();

        if (remainingBalance <= 0.0) {
            alerts.add("Your monthly allowance has been completely depleted.");
        } else if (predictedBrokeDate != null) {
            alerts.add("At your current spending pace, your allowance is projected to run out on "
                    + predictedBrokeDate + ".");
        }

        for (Budget budget : activeBudgets) {
            if ("EXCEEDED".equals(budget.getAlertStatus())) {
                alerts.add("Category '" + budget.getCategoryName() + "' exceeded its limit ("
                        + CurrencyFormatter.formatPercentage(budget.getUsagePercentage()) + " used).");
            } else if ("WARNING".equals(budget.getAlertStatus())) {
                alerts.add("Category '" + budget.getCategoryName() + "' is approaching its limit ("
                        + CurrencyFormatter.formatPercentage(budget.getUsagePercentage()) + " used).");
            }
        }

        if (alerts.isEmpty()) {
            alerts.add("No overspending alerts detected for this month.");
        }
        return alerts;
    }

    private List<String> buildRecommendations(
            double dailySafeToSpend,
            double averageDailySpend,
            double projectedEndOfMonthBalance,
            LocalDate predictedBrokeDate,
            Map<String, Double> categoryTotals,
            List<Budget> activeBudgets) {
        List<String> recommendations = new ArrayList<>();

        if (predictedBrokeDate != null) {
            double dailyReductionNeeded = Math.max(0.0, averageDailySpend - dailySafeToSpend);
            recommendations.add("Keep daily spending under " + CurrencyFormatter.formatRinggit(dailySafeToSpend)
                    + " (reduce by ~" + CurrencyFormatter.formatRinggit(dailyReductionNeeded)
                    + "/day) to avoid running out before month-end.");
        } else {
            recommendations.add("Great pacing! You are projected to save "
                    + CurrencyFormatter.formatRinggit(projectedEndOfMonthBalance)
                    + " by the end of the month.");
        }

        if (!categoryTotals.isEmpty()) {
            Map.Entry<String, Double> topCategory = categoryTotals.entrySet().iterator().next();
            recommendations.add("Highest expense category so far: " + topCategory.getKey() + " ("
                    + CurrencyFormatter.formatRinggit(topCategory.getValue()) + ").");
        }

        if (activeBudgets.isEmpty()) {
            recommendations.add("Set category budgets in the Budgets tab to unlock category-level overspending alerts.");
        }

        return recommendations;
    }
}
