package com.unibudget.view;

import com.unibudget.controller.BudgetController;
import com.unibudget.controller.TransactionController;
import com.unibudget.model.Budget;
import com.unibudget.model.User;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

/**
 * Interactive data visualization dashboard powered by JFreeChart,
 * paired with one-click OpenPDF monthly report export.
 */
public class AnalyticsPanel extends JPanel implements RefreshableView {

    private final User currentUser;
    private final TransactionController transactionController;
    private final BudgetController budgetController;
    private final Runnable onExportPdfRequested;

    private JPanel chartsContainer;

    public AnalyticsPanel(
            User currentUser,
            TransactionController transactionController,
            BudgetController budgetController,
            String initialMonthYear,
            Runnable onExportPdfRequested) {
        this.currentUser = currentUser;
        this.transactionController = transactionController;
        this.budgetController = budgetController;
        this.onExportPdfRequested = onExportPdfRequested;
        initializeUserInterface();
        refreshData(initialMonthYear);
    }

    private void initializeUserInterface() {
        setLayout(new BorderLayout(0, 12));
        setBackground(ThemePalette.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel headerCard = ThemePalette.createCardPanel(12);
        headerCard.setLayout(new BorderLayout());

        JPanel titleStack = new JPanel(new GridLayout(2, 1));
        titleStack.setOpaque(false);
        JLabel titleLabel = new JLabel("Spending Analytics & Budget Comparison (JFreeChart)");
        titleLabel.setFont(ThemePalette.SECTION_FONT);
        titleLabel.setForeground(ThemePalette.TEXT_PRIMARY);
        JLabel subtitleLabel = new JLabel("Visual breakdown of category expenses and monthly budget utilization.");
        subtitleLabel.setFont(ThemePalette.BODY_FONT);
        subtitleLabel.setForeground(ThemePalette.TEXT_MUTED);
        titleStack.add(titleLabel);
        titleStack.add(subtitleLabel);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        buttonPanel.setOpaque(false);
        JButton exportPdfButton = ThemePalette.createPrimaryButton("Export Monthly PDF Report");
        exportPdfButton.addActionListener(event -> onExportPdfRequested.run());
        buttonPanel.add(exportPdfButton);

        headerCard.add(titleStack, BorderLayout.WEST);
        headerCard.add(buttonPanel, BorderLayout.EAST);

        chartsContainer = new JPanel(new GridLayout(2, 1, 0, 14));
        chartsContainer.setOpaque(false);

        add(headerCard, BorderLayout.NORTH);
        add(chartsContainer, BorderLayout.CENTER);
    }

    @Override
    public void refreshData(String monthYear) {
        chartsContainer.removeAll();
        try {
            Map<String, Double> expenseTotalsByCategory = transactionController.getExpenseTotalsByCategory(
                    currentUser.getUserId(), monthYear);
            List<Budget> activeBudgets = budgetController.getActiveBudgetsForMonth(
                    currentUser.getUserId(), monthYear);
            Map<String, Double> dailyExpenseTotals = transactionController.getDailyExpenseTotalsForMonth(
                    currentUser.getUserId(), monthYear);

            JPanel topChartsRow = new JPanel(new GridLayout(1, 2, 14, 0));
            topChartsRow.setOpaque(false);

            JPanel pieCard = ThemePalette.createCardPanel(10);
            pieCard.setLayout(new BorderLayout());
            pieCard.add(createExpensePieChartPanel(expenseTotalsByCategory, monthYear), BorderLayout.CENTER);

            JPanel barCard = ThemePalette.createCardPanel(10);
            barCard.setLayout(new BorderLayout());
            barCard.add(createBudgetComparisonBarChartPanel(activeBudgets, monthYear), BorderLayout.CENTER);

            topChartsRow.add(pieCard);
            topChartsRow.add(barCard);

            JPanel trendCard = ThemePalette.createCardPanel(10);
            trendCard.setLayout(new BorderLayout());
            trendCard.add(createDailyTrendLineChartPanel(dailyExpenseTotals, monthYear), BorderLayout.CENTER);

            chartsContainer.add(topChartsRow);
            chartsContainer.add(trendCard);
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Error generating charts:\n" + exception.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }

        chartsContainer.revalidate();
        chartsContainer.repaint();
    }

    private ChartPanel createExpensePieChartPanel(Map<String, Double> expenseTotals, String monthYear) {
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        if (expenseTotals.isEmpty()) {
            dataset.setValue("No Expenses Recorded", 1.0);
        } else {
            for (Map.Entry<String, Double> entry : expenseTotals.entrySet()) {
                if (entry.getValue() > 0.0) {
                    dataset.setValue(entry.getKey(), entry.getValue());
                }
            }
        }

        JFreeChart pieChart = ChartFactory.createPieChart(
                "Expenses by Category (" + monthYear + ")",
                dataset,
                true,
                true,
                false);
        pieChart.setBackgroundPaint(Color.WHITE);
        pieChart.getTitle().setFont(new Font("SansSerif", Font.BOLD, 14));

        PiePlot<?> piePlot = (PiePlot<?>) pieChart.getPlot();
        piePlot.setBackgroundPaint(Color.WHITE);
        piePlot.setOutlineVisible(false);
        piePlot.setLabelFont(new Font("SansSerif", Font.PLAIN, 11));
        piePlot.setLabelBackgroundPaint(new Color(248, 250, 252));

        ChartPanel chartPanel = new ChartPanel(pieChart);
        chartPanel.setMouseWheelEnabled(true);
        return chartPanel;
    }

    private ChartPanel createBudgetComparisonBarChartPanel(List<Budget> activeBudgets, String monthYear) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        for (Budget budget : activeBudgets) {
            dataset.addValue(budget.getMonthlyLimit(), "Monthly Limit (RM)", budget.getCategoryName());
            dataset.addValue(budget.getSpentAmount(), "Actual Spent (RM)", budget.getCategoryName());
        }

        JFreeChart barChart = ChartFactory.createBarChart(
                "Budget Limit vs. Actual Spent (" + monthYear + ")",
                null,
                "Amount (RM)",
                dataset,
                PlotOrientation.VERTICAL,
                true,
                true,
                false);
        barChart.setBackgroundPaint(Color.WHITE);
        barChart.getTitle().setFont(new Font("SansSerif", Font.BOLD, 14));

        CategoryPlot categoryPlot = barChart.getCategoryPlot();
        categoryPlot.setBackgroundPaint(Color.WHITE);
        categoryPlot.setRangeGridlinePaint(ThemePalette.BORDER);
        categoryPlot.setOutlineVisible(false);

        CategoryAxis domainAxis = categoryPlot.getDomainAxis();
        domainAxis.setCategoryLabelPositions(
                CategoryLabelPositions.createUpRotationLabelPositions(Math.PI / 6.0));
        domainAxis.setMaximumCategoryLabelWidthRatio(1.2f);
        domainAxis.setTickLabelFont(new Font("SansSerif", Font.PLAIN, 11));

        BarRenderer barRenderer = (BarRenderer) categoryPlot.getRenderer();
        barRenderer.setSeriesPaint(0, ThemePalette.PRIMARY);
        barRenderer.setSeriesPaint(1, new Color(234, 88, 12));
        barRenderer.setDrawBarOutline(false);
        barRenderer.setItemMargin(0.15);

        ChartPanel chartPanel = new ChartPanel(barChart);
        chartPanel.setMouseWheelEnabled(true);
        return chartPanel;
    }

    private ChartPanel createDailyTrendLineChartPanel(Map<String, Double> dailyTotals, String monthYear) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        for (Map.Entry<String, Double> entry : dailyTotals.entrySet()) {
            dataset.addValue(entry.getValue(), "Daily Expense (RM)", entry.getKey());
        }

        JFreeChart lineChart = ChartFactory.createLineChart(
                "Daily Spending Trend (" + monthYear + ")",
                "Date",
                "Amount (RM)",
                dataset,
                PlotOrientation.VERTICAL,
                false,
                true,
                false);
        lineChart.setBackgroundPaint(Color.WHITE);
        lineChart.getTitle().setFont(new Font("SansSerif", Font.BOLD, 14));

        CategoryPlot categoryPlot = lineChart.getCategoryPlot();
        categoryPlot.setBackgroundPaint(Color.WHITE);
        categoryPlot.setRangeGridlinePaint(ThemePalette.BORDER);
        categoryPlot.setOutlineVisible(false);

        LineAndShapeRenderer lineRenderer = (LineAndShapeRenderer) categoryPlot.getRenderer();
        lineRenderer.setSeriesPaint(0, ThemePalette.ACCENT);
        lineRenderer.setSeriesStroke(0, new BasicStroke(2.5f));
        lineRenderer.setDefaultShapesVisible(true);

        ChartPanel chartPanel = new ChartPanel(lineChart);
        chartPanel.setMouseWheelEnabled(true);
        return chartPanel;
    }
}
