package com.unibudget.view;

import com.unibudget.controller.ForecastController;
import com.unibudget.controller.TransactionController;
import com.unibudget.model.Category;
import com.unibudget.model.ForecastSummary;
import com.unibudget.model.Transaction;
import com.unibudget.model.User;
import com.unibudget.util.CurrencyFormatter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Dashboard Overview panel showcasing KPI summary cards, Smart Allowance Forecaster,
 * concise budget insights, and recent monthly transactions.
 */
public class OverviewPanel extends JPanel implements RefreshableView {

    private static final DateTimeFormatter DISPLAY_DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMM yyyy");
    private static final int MAX_RECENT_TRANSACTIONS = 10;

    private final User currentUser;
    private final ForecastController forecastController;
    private final TransactionController transactionController;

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
    private JTextArea insightsTextArea;

    private JLabel recentTransactionsSubtitleLabel;
    private DefaultTableModel recentTransactionsModel;
    private JTable recentTransactionsTable;

    private ForecastSummary latestForecastSummary;

    public OverviewPanel(
            User currentUser,
            ForecastController forecastController,
            TransactionController transactionController,
            String initialMonthYear) {
        this.currentUser = currentUser;
        this.forecastController = forecastController;
        this.transactionController = transactionController;
        initializeUserInterface();
        refreshData(initialMonthYear);
    }

    private void initializeUserInterface() {
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemePalette.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        add(createKpiCardsRow(), BorderLayout.NORTH);
        add(createMainContentGrid(), BorderLayout.CENTER);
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

    private JPanel createMainContentGrid() {
        JPanel mainGrid = new JPanel(new GridLayout(1, 2, 14, 0));
        mainGrid.setOpaque(false);

        mainGrid.add(createForecasterCard());
        mainGrid.add(createRecentTransactionsCard());
        return mainGrid;
    }

    private JPanel createForecasterCard() {
        JPanel card = ThemePalette.createCardPanel(18);
        card.setLayout(new BorderLayout(0, 14));

        JPanel topMetricsPanel = new JPanel();
        topMetricsPanel.setOpaque(false);
        topMetricsPanel.setLayout(new BoxLayout(topMetricsPanel, BoxLayout.Y_AXIS));

        JLabel sectionTitle = new JLabel("Smart Allowance Forecaster");
        sectionTitle.setFont(ThemePalette.SECTION_FONT);
        sectionTitle.setForeground(ThemePalette.TEXT_PRIMARY);
        sectionTitle.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Estimates how long your monthly allowance will last and scores your budget health.");
        subtitle.setFont(ThemePalette.BODY_FONT);
        subtitle.setForeground(ThemePalette.TEXT_MUTED);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        forecastBannerPanel = new JPanel(new BorderLayout(0, 6));
        forecastBannerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        forecastBannerPanel.setAlignmentX(LEFT_ALIGNMENT);
        forecastBannerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        forecastHeadlineLabel = new JLabel("Calculating forecast...");
        forecastHeadlineLabel.setFont(new Font("SansSerif", Font.BOLD, 15));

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
        healthScoreProgressBar.setPreferredSize(new Dimension(300, 26));
        healthScoreProgressBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        healthScoreProgressBar.setAlignmentX(LEFT_ALIGNMENT);

        healthStatusBadgeLabel = new JLabel("Financial Health Status: -");
        healthStatusBadgeLabel.setFont(ThemePalette.BOLD_BODY_FONT);
        healthStatusBadgeLabel.setAlignmentX(LEFT_ALIGNMENT);

        burnRateComparisonLabel = new JLabel("");
        burnRateComparisonLabel.setFont(ThemePalette.BODY_FONT);
        burnRateComparisonLabel.setForeground(ThemePalette.TEXT_MUTED);
        burnRateComparisonLabel.setAlignmentX(LEFT_ALIGNMENT);

        topMetricsPanel.add(sectionTitle);
        topMetricsPanel.add(Box.createVerticalStrut(4));
        topMetricsPanel.add(subtitle);
        topMetricsPanel.add(Box.createVerticalStrut(12));
        topMetricsPanel.add(forecastBannerPanel);
        topMetricsPanel.add(Box.createVerticalStrut(14));
        topMetricsPanel.add(healthHeading);
        topMetricsPanel.add(Box.createVerticalStrut(6));
        topMetricsPanel.add(healthScoreProgressBar);
        topMetricsPanel.add(Box.createVerticalStrut(8));
        topMetricsPanel.add(healthStatusBadgeLabel);
        topMetricsPanel.add(Box.createVerticalStrut(6));
        topMetricsPanel.add(burnRateComparisonLabel);

        JPanel insightsSection = new JPanel(new BorderLayout(0, 6));
        insightsSection.setOpaque(false);

        JLabel insightsHeading = new JLabel("Budget Insights & Advice");
        insightsHeading.setFont(ThemePalette.BOLD_BODY_FONT);
        insightsHeading.setForeground(ThemePalette.PRIMARY);

        insightsTextArea = new JTextArea();
        insightsTextArea.setEditable(false);
        insightsTextArea.setLineWrap(true);
        insightsTextArea.setWrapStyleWord(true);
        insightsTextArea.setFont(ThemePalette.BODY_FONT);
        insightsTextArea.setBackground(ThemePalette.PRIMARY_LIGHT);
        insightsTextArea.setForeground(ThemePalette.TEXT_PRIMARY);
        insightsTextArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JScrollPane insightsScrollPane = new JScrollPane(insightsTextArea);
        insightsScrollPane.setBorder(BorderFactory.createLineBorder(ThemePalette.BORDER, 1, true));

        insightsSection.add(insightsHeading, BorderLayout.NORTH);
        insightsSection.add(insightsScrollPane, BorderLayout.CENTER);

        card.add(topMetricsPanel, BorderLayout.NORTH);
        card.add(insightsSection, BorderLayout.CENTER);
        return card;
    }

    private JPanel createRecentTransactionsCard() {
        JPanel card = ThemePalette.createCardPanel(18);
        card.setLayout(new BorderLayout(0, 12));

        JPanel headerPanel = new JPanel(new BorderLayout(0, 4));
        headerPanel.setOpaque(false);

        JLabel sectionTitle = new JLabel("Recent Transactions");
        sectionTitle.setFont(ThemePalette.SECTION_FONT);
        sectionTitle.setForeground(ThemePalette.TEXT_PRIMARY);

        recentTransactionsSubtitleLabel = new JLabel("Latest activity for this month");
        recentTransactionsSubtitleLabel.setFont(ThemePalette.BODY_FONT);
        recentTransactionsSubtitleLabel.setForeground(ThemePalette.TEXT_MUTED);

        headerPanel.add(sectionTitle, BorderLayout.NORTH);
        headerPanel.add(recentTransactionsSubtitleLabel, BorderLayout.SOUTH);

        recentTransactionsModel = new DefaultTableModel(
                new String[]{"Date", "Title", "Category", "Amount"}, 0) {
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };

        recentTransactionsTable = new JTable(recentTransactionsModel);
        recentTransactionsTable.setRowHeight(28);
        recentTransactionsTable.setFont(ThemePalette.BODY_FONT);
        recentTransactionsTable.getTableHeader().setFont(ThemePalette.BOLD_BODY_FONT);
        recentTransactionsTable.setFocusable(false);
        recentTransactionsTable.setRowSelectionAllowed(false);

        recentTransactionsTable.getColumnModel().getColumn(0).setPreferredWidth(90);
        recentTransactionsTable.getColumnModel().getColumn(1).setPreferredWidth(185);
        recentTransactionsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        recentTransactionsTable.getColumnModel().getColumn(3).setPreferredWidth(100);

        recentTransactionsTable.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean isSelected,
                    boolean hasFocus,
                    int rowIndex,
                    int columnIndex) {
                Component component = super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, rowIndex, columnIndex);
                setHorizontalAlignment(SwingConstants.RIGHT);
                String amountText = value == null ? "" : value.toString();
                if (amountText.startsWith("+")) {
                    setForeground(ThemePalette.SUCCESS);
                } else {
                    setForeground(ThemePalette.DANGER);
                }
                return component;
            }
        });

        card.add(headerPanel, BorderLayout.NORTH);
        card.add(new JScrollPane(recentTransactionsTable), BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refreshData(String monthYear) {
        try {
            latestForecastSummary = forecastController.generateMonthlyForecast(currentUser, monthYear);
            renderSummary(latestForecastSummary);

            List<Transaction> activeTransactions = transactionController.searchActiveTransactions(
                    currentUser.getUserId(), monthYear, null, null, null);
            renderRecentTransactions(activeTransactions, monthYear);
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Error loading overview data:\n" + exception.getMessage(),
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

        if (summary.getRemainingBalance() <= 0.0) {
            forecastBannerPanel.setBackground(ThemePalette.DANGER_LIGHT);
            forecastHeadlineLabel.setForeground(ThemePalette.DANGER);
            forecastHeadlineLabel.setText("Monthly allowance has been depleted");
            forecastDetailsLabel.setText(
                    "Total spending (" + CurrencyFormatter.formatRinggit(summary.getTotalExpenses())
                            + ") has exceeded your available funds.");
        } else if (summary.getPredictedBrokeDate() != null) {
            forecastBannerPanel.setBackground(ThemePalette.DANGER_LIGHT);
            forecastHeadlineLabel.setForeground(ThemePalette.DANGER);
            forecastHeadlineLabel.setText(
                    "Allowance estimated to run out on "
                            + summary.getPredictedBrokeDate().format(DISPLAY_DATE_FORMATTER));
            forecastDetailsLabel.setText(
                    "Projected monthly spend (" + CurrencyFormatter.formatRinggit(summary.getProjectedMonthlySpend())
                            + ") exceeds available funds by "
                            + CurrencyFormatter.formatRinggit(Math.abs(summary.getProjectedEndOfMonthBalance())) + ".");
        } else {
            forecastBannerPanel.setBackground(ThemePalette.SUCCESS_LIGHT);
            forecastHeadlineLabel.setForeground(ThemePalette.SUCCESS);
            forecastHeadlineLabel.setText(
                    "Projected month-end savings: " + CurrencyFormatter.formatRinggit(summary.getProjectedEndOfMonthBalance()));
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
                "Current Daily Spend: " + CurrencyFormatter.formatRinggit(summary.getAverageDailySpend())
                        + "/day   |   Safe Daily Cap: " + CurrencyFormatter.formatRinggit(summary.getDailySafeToSpend()) + "/day");

        StringBuilder insightsBuilder = new StringBuilder();
        for (String alert : summary.getAlerts()) {
            insightsBuilder.append("• [Warning] ").append(alert).append("\n\n");
        }
        for (String recommendation : summary.getRecommendations()) {
            insightsBuilder.append("• ").append(recommendation).append("\n\n");
        }
        insightsTextArea.setText(insightsBuilder.toString().trim());
        insightsTextArea.setCaretPosition(0);
    }

    private void renderRecentTransactions(List<Transaction> activeTransactions, String monthYear) {
        recentTransactionsModel.setRowCount(0);
        int visibleCount = Math.min(MAX_RECENT_TRANSACTIONS, activeTransactions.size());
        recentTransactionsSubtitleLabel.setText(
                "Showing " + visibleCount + " of " + activeTransactions.size() + " transaction(s) in " + monthYear);

        for (int index = 0; index < visibleCount; index++) {
            Transaction transaction = activeTransactions.get(index);
            boolean isIncome = Category.TYPE_INCOME.equals(transaction.getCategoryType());
            String formattedAmount = (isIncome ? "+ " : "- ") + CurrencyFormatter.formatRinggit(transaction.getAmount());
            recentTransactionsModel.addRow(new Object[]{
                    transaction.getTransactionDate() != null ? transaction.getTransactionDate().toString() : "",
                    transaction.getTitle(),
                    transaction.getCategoryName(),
                    formattedAmount
            });
        }
    }

    public ForecastSummary getLatestForecastSummary() {
        return latestForecastSummary;
    }
}
