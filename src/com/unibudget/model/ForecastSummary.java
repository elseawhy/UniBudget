package com.unibudget.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Holds calculated monthly allowance metrics, burnout/broke-date forecast,
 * financial health score, and smart student spending recommendations.
 */
public class ForecastSummary {

    private String monthYear;
    private double monthlyAllowance;
    private double extraIncome;
    private double totalAvailableFunds;
    private double totalExpenses;
    private double remainingBalance;
    private int daysInMonth;
    private int elapsedDays;
    private int remainingDays;
    private double averageDailySpend;
    private double dailySafeToSpend;
    private double projectedMonthlySpend;
    private double projectedEndOfMonthBalance;
    private LocalDate predictedBrokeDate;
    private int budgetHealthScore;
    private String healthStatusLabel;
    private List<String> alerts = new ArrayList<>();
    private List<String> recommendations = new ArrayList<>();
    private Map<String, Double> topExpenseCategories = new LinkedHashMap<>();

    public String getMonthYear() {
        return monthYear;
    }

    public void setMonthYear(String monthYear) {
        this.monthYear = monthYear;
    }

    public double getMonthlyAllowance() {
        return monthlyAllowance;
    }

    public void setMonthlyAllowance(double monthlyAllowance) {
        this.monthlyAllowance = monthlyAllowance;
    }

    public double getExtraIncome() {
        return extraIncome;
    }

    public void setExtraIncome(double extraIncome) {
        this.extraIncome = extraIncome;
    }

    public double getTotalAvailableFunds() {
        return totalAvailableFunds;
    }

    public void setTotalAvailableFunds(double totalAvailableFunds) {
        this.totalAvailableFunds = totalAvailableFunds;
    }

    public double getTotalExpenses() {
        return totalExpenses;
    }

    public void setTotalExpenses(double totalExpenses) {
        this.totalExpenses = totalExpenses;
    }

    public double getRemainingBalance() {
        return remainingBalance;
    }

    public void setRemainingBalance(double remainingBalance) {
        this.remainingBalance = remainingBalance;
    }

    public int getDaysInMonth() {
        return daysInMonth;
    }

    public void setDaysInMonth(int daysInMonth) {
        this.daysInMonth = daysInMonth;
    }

    public int getElapsedDays() {
        return elapsedDays;
    }

    public void setElapsedDays(int elapsedDays) {
        this.elapsedDays = elapsedDays;
    }

    public int getRemainingDays() {
        return remainingDays;
    }

    public void setRemainingDays(int remainingDays) {
        this.remainingDays = remainingDays;
    }

    public double getAverageDailySpend() {
        return averageDailySpend;
    }

    public void setAverageDailySpend(double averageDailySpend) {
        this.averageDailySpend = averageDailySpend;
    }

    public double getDailySafeToSpend() {
        return dailySafeToSpend;
    }

    public void setDailySafeToSpend(double dailySafeToSpend) {
        this.dailySafeToSpend = dailySafeToSpend;
    }

    public double getProjectedMonthlySpend() {
        return projectedMonthlySpend;
    }

    public void setProjectedMonthlySpend(double projectedMonthlySpend) {
        this.projectedMonthlySpend = projectedMonthlySpend;
    }

    public double getProjectedEndOfMonthBalance() {
        return projectedEndOfMonthBalance;
    }

    public void setProjectedEndOfMonthBalance(double projectedEndOfMonthBalance) {
        this.projectedEndOfMonthBalance = projectedEndOfMonthBalance;
    }

    public LocalDate getPredictedBrokeDate() {
        return predictedBrokeDate;
    }

    public void setPredictedBrokeDate(LocalDate predictedBrokeDate) {
        this.predictedBrokeDate = predictedBrokeDate;
    }

    public int getBudgetHealthScore() {
        return budgetHealthScore;
    }

    public void setBudgetHealthScore(int budgetHealthScore) {
        this.budgetHealthScore = budgetHealthScore;
    }

    public String getHealthStatusLabel() {
        return healthStatusLabel;
    }

    public void setHealthStatusLabel(String healthStatusLabel) {
        this.healthStatusLabel = healthStatusLabel;
    }

    public List<String> getAlerts() {
        return Collections.unmodifiableList(alerts);
    }

    public void setAlerts(List<String> alerts) {
        this.alerts = new ArrayList<>(alerts);
    }

    public List<String> getRecommendations() {
        return Collections.unmodifiableList(recommendations);
    }

    public void setRecommendations(List<String> recommendations) {
        this.recommendations = new ArrayList<>(recommendations);
    }

    public Map<String, Double> getTopExpenseCategories() {
        return Collections.unmodifiableMap(topExpenseCategories);
    }

    public void setTopExpenseCategories(Map<String, Double> topExpenseCategories) {
        this.topExpenseCategories = new LinkedHashMap<>(topExpenseCategories);
    }
}
