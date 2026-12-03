package com.unibudget.view;

import com.unibudget.controller.ForecastController;
import com.unibudget.model.ForecastSummary;
import com.unibudget.model.User;
import com.unibudget.util.CurrencyFormatter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/**
 * Dashboard Overview panel showcasing KPI summary cards, Smart Allowance Forecaster,
 * Budget Health Score, and personalized student spending alerts/recommendations.
 */
public class OverviewPanel extends JPanel implements RefreshableView {

    private final User currentUser;
    private final ForecastController forecastController;

    private JLabel availableFundsValueLabel;
    private JLabel availableFundsDetailLabel;
    private JLabel totalExpensesValueLabel;
    private JLabel totalExpensesDetailLabel;
    private JLabel remainingBalanceValueLabel;
    private JLabel remainingBalanceDetailLabel;
    private JLabel dailySafeValueLabel;
    private JLabel dailySafeDetailLabel;

    private JPanel forecastBannerPanel;
    private JLabel forecastHeadlineLabel;
    private JLabel forecastDetailsLabel;
    private JProgressBar healthScoreProgressBar;
    private JLabel healthStatusBadgeLabel;
    private JLabel burnRateComparisonLabel;
    private JTextArea topCategoriesTextArea;
    private JTextArea alertsTextArea;
    private JTextArea recommendationsTextArea;

    private ForecastSummary latestForecastSummary;

    public OverviewPanel(User currentUser, ForecastController forecastController, String initialMonthYear) {
        this.currentUser = currentUser;
        this.forecastController = forecastController;
        initializeUserInterface();
        refreshData(initialMonthYear);
    }

    private void initializeUserInterface() {
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemePalette.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        add(createKpiCardsRow(), BorderLayout.NORTH);
        add(createForecastAndInsightsSection(), BorderLayout.CENTER);
    }

    private JPanel createKpiCardsRow() {
        JPanel kpiRow = new JPanel(new GridLayout(1, 4, 12, 0));
        kpiRow.setOpaque(false);

        availableFundsValueLabel = new JLabel("RM 0.00");
        availableFundsDetailLabel = new JLabel("Allowance + Extra Income");
        kpiRow.add(buildKpiCard(
                "Total Available Funds",
                availableFundsValueLabel,
                availableFundsDetailLabel,
                ThemePalette.PRIMARY));

        totalExpensesValueLabel = new JLabel("RM 0.00");
        totalExpensesDetailLabel = new JLabel("Active expenses this month");
        kpiRow.add(buildKpiCard(
                "Total Expenses",
                totalExpensesValueLabel,
                totalExpensesDetailLabel,
                ThemePalette.DANGER));

        remainingBalanceValueLabel = new JLabel("RM 0.00");
        remainingBalanceDetailLabel = new JLabel("Remaining for this month");
        kpiRow.add(buildKpiCard(
                "Remaining Balance",
                remainingBalanceValueLabel,
                remainingBalanceDetailLabel,
                ThemePalette.SUCCESS));

        dailySafeValueLabel = new JLabel("RM 0.00");
        dailySafeDetailLabel = new JLabel("Safe daily spending cap");
        kpiRow.add(buildKpiCard(
                "Daily Safe-to-Spend",
                dailySafeValueLabel,
                dailySafeDetailLabel,
                ThemePalette.ACCENT));

        return kpiRow;
    }

    private JPanel buildKpiCard(
            String titleText,
            JLabel valueLabel,
            JLabel detailLabel,
            Color accentColor) {
        JPanel card = ThemePalette.createCardPanel(14);
        card.setLayout(new BorderLayout(0, 6));

        JLabel titleLabel = new JLabel(titleText);
        titleLabel.setFont(ThemePalette.BOLD_BODY_FONT);
        titleLabel.setForeground(ThemePalette.TEXT_MUTED);

        valueLabel.setFont(ThemePalette.KPI_VALUE_FONT);
        valueLabel.setForeground(accentColor);

        detailLabel.setFont(ThemePalette.BODY_FONT);
        detailLabel.setForeground(ThemePalette.TEXT_MUTED);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(detailLabel, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createForecastAndInsightsSection() {
        JPanel mainGrid = new JPanel(new GridLayout(1, 2, 14, 0));
        mainGrid.setOpaque(false);

        mainGrid.add(createForecasterCard());
        mainGrid.add(createAlertsAndRecommendationsCard());
        return mainGrid;
    }

    private JPanel createForecasterCard() {
        JPanel card = ThemePalette.createCardPanel(18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel sectionTitle = new JLabel("Smart Allowance Forecaster");
        sectionTitle.setFont(ThemePalette.SECTION_FONT);
        sectionTitle.setForeground(ThemePalette.TEXT_PRIMARY);
        sectionTitle.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Predicts your allowance runway and scores your monthly budget health.");
        subtitle.setFont(ThemePalette.BODY_FONT);
        subtitle.setForeground(ThemePalette.TEXT_MUTED);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        forecastBannerPanel = new JPanel(new BorderLayout(0, 4));
        forecastBannerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        forecastBannerPanel.setAlignmentX(LEFT_ALIGNMENT);
        forecastBannerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 95));

        forecastHeadlineLabel = new JLabel("Calculating forecast...");
        forecastHeadlineLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 16));

        forecastDetailsLabel = new JLabel("");
        forecastDetailsLabel.setFont(ThemePalette.BODY_FONT);

        forecastBannerPanel.add(forecastHeadlineLabel, BorderLayout.NORTH);
        forecastBannerPanel.add(forecastDetailsLabel, BorderLayout.CENTER);

        JLabel healthHeading = new JLabel("Budget Health Score");
        healthHeading.setFont(ThemePalette.BOLD_BODY_FONT);
        healthHeading.setForeground(ThemePalette.TEXT_PRIMARY);
        healthHeading.setAlignmentX(LEFT_ALIGNMENT);

        healthScoreProgressBar = new JProgressBar(0, 100);
        healthScoreProgressBar.setStringPainted(true);
        healthScoreProgressBar.setPreferredSize(new Dimension(300, 28));
        healthScoreProgressBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        healthScoreProgressBar.setAlignmentX(LEFT_ALIGNMENT);

        healthStatusBadgeLabel = new JLabel("Status: -");
        healthStatusBadgeLabel.setFont(ThemePalette.BOLD_BODY_FONT);
        healthStatusBadgeLabel.setAlignmentX(LEFT_ALIGNMENT);

        burnRateComparisonLabel = new JLabel("");
        burnRateComparisonLabel.setFont(ThemePalette.BODY_FONT);
        burnRateComparisonLabel.setForeground(ThemePalette.TEXT_MUTED);
        burnRateComparisonLabel.setAlignmentX(LEFT_ALIGNMENT);

        JLabel topCategoriesHeading = new JLabel("Top Spending Categories");
        topCategoriesHeading.setFont(ThemePalette.BOLD_BODY_FONT);
        topCategoriesHeading.setForeground(ThemePalette.TEXT_PRIMARY);
        topCategoriesHeading.setAlignmentX(LEFT_ALIGNMENT);

        topCategoriesTextArea = createReadOnlyTextArea(ThemePalette.BACKGROUND);
        topCategoriesTextArea.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        topCategoriesTextArea.setAlignmentX(LEFT_ALIGNMENT);

        card.add(sectionTitle);
        card.add(Box.createVerticalStrut(4));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(14));
        card.add(forecastBannerPanel);
        card.add(Box.createVerticalStrut(18));
        card.add(healthHeading);
        card.add(Box.createVerticalStrut(6));
        card.add(healthScoreProgressBar);
        card.add(Box.createVerticalStrut(8));
        card.add(healthStatusBadgeLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(burnRateComparisonLabel);
        card.add(Box.createVerticalStrut(16));
        card.add(topCategoriesHeading);
        card.add(Box.createVerticalStrut(6));
        card.add(topCategoriesTextArea);
        card.add(Box.createVerticalGlue());

        return card;
    }

    private JPanel createAlertsAndRecommendationsCard() {
        JPanel card = ThemePalette.createCardPanel(18);
        card.setLayout(new GridLayout(2, 1, 0, 12));

        JPanel alertsSection = new JPanel(new BorderLayout(0, 6));
        alertsSection.setOpaque(false);
        JLabel alertsTitle = new JLabel("Overspending & Runway Alerts");
        alertsTitle.setFont(ThemePalette.SECTION_FONT);
        alertsTitle.setForeground(ThemePalette.DANGER);

        alertsTextArea = createReadOnlyTextArea(ThemePalette.DANGER_LIGHT);
        alertsSection.add(alertsTitle, BorderLayout.NORTH);
        alertsSection.add(new JScrollPane(alertsTextArea), BorderLayout.CENTER);

        JPanel recommendationsSection = new JPanel(new BorderLayout(0, 6));
        recommendationsSection.setOpaque(false);
        JLabel recommendationsTitle = new JLabel("Smart Student Recommendations");
        recommendationsTitle.setFont(ThemePalette.SECTION_FONT);
        recommendationsTitle.setForeground(ThemePalette.PRIMARY);

        recommendationsTextArea = createReadOnlyTextArea(ThemePalette.PRIMARY_LIGHT);
        recommendationsSection.add(recommendationsTitle, BorderLayout.NORTH);
        recommendationsSection.add(new JScrollPane(recommendationsTextArea), BorderLayout.CENTER);

        card.add(alertsSection);
        card.add(recommendationsSection);
        return card;
    }

    private JTextArea createReadOnlyTextArea(Color backgroundColor) {
        JTextArea textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setFont(ThemePalette.BODY_FONT);
        textArea.setBackground(backgroundColor);
        textArea.setForeground(ThemePalette.TEXT_PRIMARY);
        textArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        return textArea;
    }

    @Override
    public void refreshData(String monthYear) {
        try {
            latestForecastSummary = forecastController.generateMonthlyForecast(currentUser, monthYear);
            renderSummary(latestForecastSummary);
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Error calculating allowance forecast:\n" + exception.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void renderSummary(ForecastSummary summary) {
        availableFundsValueLabel.setText(CurrencyFormatter.formatRinggit(summary.getTotalAvailableFunds()));
        availableFundsDetailLabel.setText(
                "Allowance " + CurrencyFormatter.formatRinggit(summary.getMonthlyAllowance())
                        + " + Extra " + CurrencyFormatter.formatRinggit(summary.getExtraIncome()));

        totalExpensesValueLabel.setText(CurrencyFormatter.formatRinggit(summary.getTotalExpenses()));
        totalExpensesDetailLabel.setText(
                "Avg " + CurrencyFormatter.formatRinggit(summary.getAverageDailySpend())
                        + "/day (Day " + summary.getElapsedDays() + " of " + summary.getDaysInMonth() + ")");

        remainingBalanceValueLabel.setText(CurrencyFormatter.formatRinggit(summary.getRemainingBalance()));
        remainingBalanceValueLabel.setForeground(
                summary.getRemainingBalance() >= 0.0 ? ThemePalette.SUCCESS : ThemePalette.DANGER);
        remainingBalanceDetailLabel.setText(summary.getRemainingDays() + " day(s) remaining in " + summary.getMonthYear());

        dailySafeValueLabel.setText(CurrencyFormatter.formatRinggit(summary.getDailySafeToSpend()));
        dailySafeDetailLabel.setText("Recommended max spend per day");

        if (summary.getPredictedBrokeDate() != null) {
            forecastBannerPanel.setBackground(ThemePalette.DANGER_LIGHT);
            forecastHeadlineLabel.setForeground(ThemePalette.DANGER);
            forecastHeadlineLabel.setText("Projected Broke Date: " + summary.getPredictedBrokeDate());
            forecastDetailsLabel.setText(
                    "Projected monthly spend (" + CurrencyFormatter.formatRinggit(summary.getProjectedMonthlySpend())
                            + ") exceeds available funds by "
                            + CurrencyFormatter.formatRinggit(Math.abs(summary.getProjectedEndOfMonthBalance())) + ".");
        } else {
            forecastBannerPanel.setBackground(ThemePalette.SUCCESS_LIGHT);
            forecastHeadlineLabel.setForeground(ThemePalette.SUCCESS);
            forecastHeadlineLabel.setText(
                    "Projected Month-End Savings: " + CurrencyFormatter.formatRinggit(summary.getProjectedEndOfMonthBalance()));
            forecastDetailsLabel.setText(
                    "Projected monthly spend (" + CurrencyFormatter.formatRinggit(summary.getProjectedMonthlySpend())
                            + ") stays comfortably within your available funds.");
        }

        int healthScore = summary.getBudgetHealthScore();
        healthScoreProgressBar.setValue(healthScore);
        healthScoreProgressBar.setString(healthScore + " / 100 (" + summary.getHealthStatusLabel() + ")");
        if (healthScore >= 70) {
            healthScoreProgressBar.setForeground(ThemePalette.SUCCESS);
            healthStatusBadgeLabel.setForeground(ThemePalette.SUCCESS);
        } else if (healthScore >= 45) {
            healthScoreProgressBar.setForeground(ThemePalette.WARNING);
            healthStatusBadgeLabel.setForeground(ThemePalette.WARNING);
        } else {
            healthScoreProgressBar.setForeground(ThemePalette.DANGER);
            healthStatusBadgeLabel.setForeground(ThemePalette.DANGER);
        }
        healthStatusBadgeLabel.setText("Financial Health Status: " + summary.getHealthStatusLabel());

        burnRateComparisonLabel.setText(
                "Current Burn Rate: " + CurrencyFormatter.formatRinggit(summary.getAverageDailySpend())
                        + "/day  vs.  Safe Cap: " + CurrencyFormatter.formatRinggit(summary.getDailySafeToSpend()) + "/day");

        StringBuilder topCategoriesBuilder = new StringBuilder();
        if (summary.getTopExpenseCategories().isEmpty()) {
            topCategoriesBuilder.append("No expenses recorded for this month yet.");
        } else {
            int rank = 1;
            for (Map.Entry<String, Double> entry : summary.getTopExpenseCategories().entrySet()) {
                double sharePercent = summary.getTotalExpenses() > 0.0
                        ? (entry.getValue() / summary.getTotalExpenses()) * 100.0
                        : 0.0;
                topCategoriesBuilder.append(rank).append(". ")
                        .append(entry.getKey()).append(" — ")
                        .append(CurrencyFormatter.formatRinggit(entry.getValue()))
                        .append(" (").append(CurrencyFormatter.formatPercentage(sharePercent)).append(")\n");
                rank++;
            }
        }
        topCategoriesTextArea.setText(topCategoriesBuilder.toString().trim());
        topCategoriesTextArea.setCaretPosition(0);

        StringBuilder alertsBuilder = new StringBuilder();
        for (String alert : summary.getAlerts()) {
            alertsBuilder.append("• ").append(alert).append("\n\n");
        }
        alertsTextArea.setText(alertsBuilder.toString().trim());
        alertsTextArea.setCaretPosition(0);

        StringBuilder recommendationsBuilder = new StringBuilder();
        for (String recommendation : summary.getRecommendations()) {
            recommendationsBuilder.append("• ").append(recommendation).append("\n\n");
        }
        recommendationsTextArea.setText(recommendationsBuilder.toString().trim());
        recommendationsTextArea.setCaretPosition(0);
    }

    public ForecastSummary getLatestForecastSummary() {
        return latestForecastSummary;
    }
}
