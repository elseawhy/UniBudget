package com.unibudget.view;

import com.unibudget.controller.AuthController;
import com.unibudget.controller.BudgetController;
import com.unibudget.controller.ForecastController;
import com.unibudget.controller.TransactionController;
import com.unibudget.model.Budget;
import com.unibudget.model.ForecastSummary;
import com.unibudget.model.Transaction;
import com.unibudget.model.User;
import com.unibudget.util.CurrencyFormatter;
import com.unibudget.util.PdfReportGenerator;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.time.YearMonth;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Primary application window uniting Overview & Forecaster, Transactions,
 * Budgets, Analytics (JFreeChart), Recycle Bin (Soft Delete), and PDF export.
 */
public class MainDashboardFrame extends JFrame {

    private final User currentUser;
    private final AuthController authController;
    private final TransactionController transactionController;
    private final BudgetController budgetController;
    private final ForecastController forecastController;
    private final Runnable onLogout;

    private JComboBox<String> monthSelectorComboBox;
    private JLabel studentMetaLabel;

    private OverviewPanel overviewPanel;
    private TransactionPanel transactionPanel;
    private BudgetPanel budgetPanel;
    private AnalyticsPanel analyticsPanel;
    private TrashPanel trashPanel;

    public MainDashboardFrame(
            User currentUser,
            AuthController authController,
            Runnable onLogout) {
        this.currentUser = currentUser;
        this.authController = authController;
        this.transactionController = new TransactionController();
        this.budgetController = new BudgetController();
        this.forecastController = new ForecastController();
        this.onLogout = onLogout;
        initializeUserInterface();
    }

    private void initializeUserInterface() {
        setTitle("UniBudget - Smart Student Expense & Allowance Forecaster");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 720));
        setPreferredSize(new Dimension(1180, 760));
        getContentPane().setBackground(ThemePalette.BACKGROUND);
        setLayout(new BorderLayout());

        String initialMonthYear = YearMonth.now().toString();
        add(createTopNavigationBar(initialMonthYear), BorderLayout.NORTH);

        overviewPanel = new OverviewPanel(currentUser, forecastController, initialMonthYear);
        transactionPanel = new TransactionPanel(
                currentUser, transactionController, initialMonthYear, this::refreshAllTabs);
        budgetPanel = new BudgetPanel(
                currentUser, budgetController, initialMonthYear, this::refreshAllTabs);
        analyticsPanel = new AnalyticsPanel(
                currentUser, transactionController, budgetController, initialMonthYear, this::handleExportPdfReport);
        trashPanel = new TrashPanel(
                currentUser, transactionController, budgetController, this::refreshAllTabs);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(ThemePalette.BOLD_BODY_FONT);
        tabbedPane.addTab("Overview & Forecast", overviewPanel);
        tabbedPane.addTab("Transactions", transactionPanel);
        tabbedPane.addTab("Budgets", budgetPanel);
        tabbedPane.addTab("Analytics & Charts", analyticsPanel);
        tabbedPane.addTab("Recycle Bin (Soft Delete)", trashPanel);

        add(tabbedPane, BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }

    private JPanel createTopNavigationBar(String initialMonthYear) {
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setBackground(ThemePalette.PRIMARY);
        topBar.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        JPanel brandPanel = new JPanel(new BorderLayout(0, 2));
        brandPanel.setOpaque(false);

        JLabel titleLabel = new JLabel("UniBudget");
        titleLabel.setFont(ThemePalette.TITLE_FONT);
        titleLabel.setForeground(Color.WHITE);

        studentMetaLabel = new JLabel(formatStudentMetaText());
        studentMetaLabel.setFont(ThemePalette.SUBTITLE_FONT);
        studentMetaLabel.setForeground(new Color(219, 234, 254));

        brandPanel.add(titleLabel, BorderLayout.NORTH);
        brandPanel.add(studentMetaLabel, BorderLayout.SOUTH);

        JPanel controlsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        controlsPanel.setOpaque(false);

        JLabel monthLabel = new JLabel("Month:");
        monthLabel.setForeground(Color.WHITE);
        monthLabel.setFont(ThemePalette.BOLD_BODY_FONT);

        monthSelectorComboBox = new JComboBox<>(buildMonthOptions());
        monthSelectorComboBox.setSelectedItem(initialMonthYear);
        monthSelectorComboBox.addActionListener(event -> refreshAllTabs());

        JButton allowanceButton = new JButton("Update Allowance");
        allowanceButton.setFocusPainted(false);
        allowanceButton.addActionListener(event -> handleUpdateAllowance());

        JButton exportPdfButton = new JButton("Export PDF");
        exportPdfButton.setFocusPainted(false);
        exportPdfButton.addActionListener(event -> handleExportPdfReport());

        JButton logoutButton = new JButton("Sign Out");
        logoutButton.setFocusPainted(false);
        logoutButton.addActionListener(event -> {
            dispose();
            onLogout.run();
        });

        controlsPanel.add(monthLabel);
        controlsPanel.add(monthSelectorComboBox);
        controlsPanel.add(allowanceButton);
        controlsPanel.add(exportPdfButton);
        controlsPanel.add(logoutButton);

        topBar.add(brandPanel, BorderLayout.WEST);
        topBar.add(controlsPanel, BorderLayout.EAST);
        return topBar;
    }

    private String[] buildMonthOptions() {
        YearMonth currentMonth = YearMonth.now();
        String[] options = new String[7];
        options[0] = currentMonth.plusMonths(1).toString();
        for (int offset = 0; offset < 6; offset++) {
            options[offset + 1] = currentMonth.minusMonths(offset).toString();
        }
        return options;
    }

    private String formatStudentMetaText() {
        return currentUser.getFullName() + " (" + currentUser.getStudentId() + ")  |  Monthly Allowance: "
                + CurrencyFormatter.formatRinggit(currentUser.getMonthlyAllowance());
    }

    private String getSelectedMonthYear() {
        Object selectedItem = monthSelectorComboBox.getSelectedItem();
        return selectedItem != null ? selectedItem.toString() : YearMonth.now().toString();
    }

    private void refreshAllTabs() {
        String selectedMonthYear = getSelectedMonthYear();
        studentMetaLabel.setText(formatStudentMetaText());
        overviewPanel.refreshData(selectedMonthYear);
        transactionPanel.refreshData(selectedMonthYear);
        budgetPanel.refreshData(selectedMonthYear);
        analyticsPanel.refreshData(selectedMonthYear);
        trashPanel.refreshData();
    }

    private void handleUpdateAllowance() {
        String inputValue = JOptionPane.showInputDialog(
                this,
                "Enter new Monthly Allowance (RM):",
                String.format("%.2f", currentUser.getMonthlyAllowance()));
        if (inputValue == null) {
            return;
        }
        try {
            double newAllowance = Double.parseDouble(inputValue.trim());
            authController.updateMonthlyAllowance(currentUser, newAllowance);
            refreshAllTabs();
        } catch (NumberFormatException exception) {
            JOptionPane.showMessageDialog(this, "Please enter a valid number.", "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (Exception exception) {
            JOptionPane.showMessageDialog(this, "Could not update allowance:\n" + exception.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleExportPdfReport() {
        String selectedMonthYear = getSelectedMonthYear();
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save UniBudget Monthly Report (PDF)");
        fileChooser.setFileFilter(new FileNameExtensionFilter("PDF Documents (*.pdf)", "pdf"));
        fileChooser.setSelectedFile(new File("UniBudget_Report_" + selectedMonthYear + ".pdf"));

        int selectionResult = fileChooser.showSaveDialog(this);
        if (selectionResult != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File targetFile = fileChooser.getSelectedFile();
        if (!targetFile.getName().toLowerCase().endsWith(".pdf")) {
            targetFile = new File(targetFile.getAbsolutePath() + ".pdf");
        }

        try {
            ForecastSummary summary = forecastController.generateMonthlyForecast(currentUser, selectedMonthYear);
            List<Budget> activeBudgets = budgetController.getActiveBudgetsForMonth(
                    currentUser.getUserId(), selectedMonthYear);
            List<Transaction> activeTransactions = transactionController.searchActiveTransactions(
                    currentUser.getUserId(), selectedMonthYear, null, null, null);

            PdfReportGenerator.exportMonthlyReport(targetFile, currentUser, summary, activeBudgets, activeTransactions);
            JOptionPane.showMessageDialog(
                    this,
                    "PDF report exported successfully to:\n" + targetFile.getAbsolutePath(),
                    "Export Complete",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Failed to export PDF report:\n" + exception.getMessage(),
                    "Export Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
