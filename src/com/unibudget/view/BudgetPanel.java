package com.unibudget.view;

import com.unibudget.controller.BudgetController;
import com.unibudget.model.Budget;
import com.unibudget.model.Category;
import com.unibudget.model.User;
import com.unibudget.util.CurrencyFormatter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

/**
 * Displays monthly category budget limits, live spent progress, and status alerts.
 */
public class BudgetPanel extends JPanel implements RefreshableView {

    private static final String[] TABLE_COLUMNS = {
            "ID", "Category", "Month", "Monthly Limit", "Actual Spent", "Remaining", "Used %", "Status"
    };

    private final User currentUser;
    private final BudgetController budgetController;
    private final Runnable onDataChanged;

    private String selectedMonthYear;
    private List<Category> expenseCategories = new ArrayList<>();
    private List<Budget> displayedBudgets = new ArrayList<>();

    private DefaultTableModel tableModel;
    private JTable budgetTable;
    private JLabel summaryLabel;

    public BudgetPanel(
            User currentUser,
            BudgetController budgetController,
            String initialMonthYear,
            Runnable onDataChanged) {
        this.currentUser = currentUser;
        this.budgetController = budgetController;
        this.selectedMonthYear = initialMonthYear;
        this.onDataChanged = onDataChanged;
        initializeUserInterface();
        loadExpenseCategories();
        refreshData(initialMonthYear);
    }

    private void initializeUserInterface() {
        setLayout(new BorderLayout(0, 12));
        setBackground(ThemePalette.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel headerCard = ThemePalette.createCardPanel(12);
        headerCard.setLayout(new BorderLayout());
        JLabel titleLabel = new JLabel("Monthly Category Budgets & Overspending Monitor");
        titleLabel.setFont(ThemePalette.SECTION_FONT);
        titleLabel.setForeground(ThemePalette.TEXT_PRIMARY);

        JLabel subtitleLabel = new JLabel(
                "Categories at 80%+ usage trigger a WARNING; 100%+ triggers EXCEEDED.");
        subtitleLabel.setFont(ThemePalette.BODY_FONT);
        subtitleLabel.setForeground(ThemePalette.TEXT_MUTED);

        headerCard.add(titleLabel, BorderLayout.NORTH);
        headerCard.add(subtitleLabel, BorderLayout.SOUTH);

        add(headerCard, BorderLayout.NORTH);
        add(createTableCard(), BorderLayout.CENTER);
        add(createActionBar(), BorderLayout.SOUTH);
    }

    private JPanel createTableCard() {
        JPanel tableCard = ThemePalette.createCardPanel(8);
        tableCard.setLayout(new BorderLayout());

        tableModel = new DefaultTableModel(TABLE_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };

        budgetTable = new JTable(tableModel);
        budgetTable.setRowHeight(30);
        budgetTable.setFont(ThemePalette.BODY_FONT);
        budgetTable.getTableHeader().setFont(ThemePalette.BOLD_BODY_FONT);
        budgetTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        budgetTable.setAutoCreateRowSorter(true);

        DefaultTableCellRenderer rightAlignRenderer = new DefaultTableCellRenderer();
        rightAlignRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        budgetTable.getColumnModel().getColumn(3).setCellRenderer(rightAlignRenderer);
        budgetTable.getColumnModel().getColumn(4).setCellRenderer(rightAlignRenderer);
        budgetTable.getColumnModel().getColumn(5).setCellRenderer(rightAlignRenderer);
        budgetTable.getColumnModel().getColumn(6).setCellRenderer(createProgressBarRenderer());

        budgetTable.getColumnModel().getColumn(7).setCellRenderer(new DefaultTableCellRenderer() {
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
                setHorizontalAlignment(SwingConstants.CENTER);
                setFont(ThemePalette.BOLD_BODY_FONT);
                if (!isSelected) {
                    String status = String.valueOf(value);
                    if ("EXCEEDED".equals(status)) {
                        setForeground(ThemePalette.DANGER);
                        setBackground(ThemePalette.DANGER_LIGHT);
                    } else if ("WARNING".equals(status)) {
                        setForeground(ThemePalette.WARNING);
                        setBackground(ThemePalette.WARNING_LIGHT);
                    } else {
                        setForeground(ThemePalette.SUCCESS);
                        setBackground(ThemePalette.SUCCESS_LIGHT);
                    }
                }
                return component;
            }
        });

        tableCard.add(new JScrollPane(budgetTable), BorderLayout.CENTER);
        return tableCard;
    }

    private TableCellRenderer createProgressBarRenderer() {
        return (table, value, isSelected, hasFocus, rowIndex, columnIndex) -> {
            String rawText = value == null ? "0.0%" : value.toString();
            double percentage = 0.0;
            try {
                percentage = Double.parseDouble(rawText.replace("%", "").trim());
            } catch (NumberFormatException ignored) {
                percentage = 0.0;
            }

            JProgressBar progressBar = new JProgressBar(0, 100);
            progressBar.setValue((int) Math.min(100, Math.round(percentage)));
            progressBar.setStringPainted(true);
            progressBar.setString(rawText);
            if (percentage >= 100.0) {
                progressBar.setForeground(ThemePalette.DANGER);
            } else if (percentage >= 80.0) {
                progressBar.setForeground(ThemePalette.WARNING);
            } else {
                progressBar.setForeground(ThemePalette.SUCCESS);
            }
            return progressBar;
        };
    }

    private JPanel createActionBar() {
        JPanel actionPanel = new JPanel(new BorderLayout());
        actionPanel.setOpaque(false);

        summaryLabel = new JLabel("Total Allocated: RM 0.00");
        summaryLabel.setFont(ThemePalette.BOLD_BODY_FONT);
        summaryLabel.setForeground(ThemePalette.TEXT_MUTED);

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonsPanel.setOpaque(false);

        JButton autoSuggestButton = new JButton("Auto-Suggest Budgets");
        autoSuggestButton.setFocusPainted(false);
        autoSuggestButton.addActionListener(event -> handleAutoSuggestBudgets());

        JButton addBudgetButton = ThemePalette.createSuccessButton("+ Set Category Budget");
        addBudgetButton.addActionListener(event -> handleAddBudget());

        JButton editBudgetButton = ThemePalette.createPrimaryButton("Edit Limit");
        editBudgetButton.addActionListener(event -> handleEditSelected());

        JButton deleteBudgetButton = ThemePalette.createDangerButton("Soft Delete");
        deleteBudgetButton.addActionListener(event -> handleSoftDeleteSelected());

        buttonsPanel.add(autoSuggestButton);
        buttonsPanel.add(addBudgetButton);
        buttonsPanel.add(editBudgetButton);
        buttonsPanel.add(deleteBudgetButton);

        actionPanel.add(summaryLabel, BorderLayout.WEST);
        actionPanel.add(buttonsPanel, BorderLayout.EAST);
        return actionPanel;
    }

    private void loadExpenseCategories() {
        try {
            expenseCategories = budgetController.getExpenseCategories();
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Could not load expense categories:\n" + exception.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void refreshData(String monthYear) {
        this.selectedMonthYear = monthYear;
        loadExpenseCategories();
        try {
            displayedBudgets = budgetController.getActiveBudgetsForMonth(currentUser.getUserId(), monthYear);
            tableModel.setRowCount(0);

            double totalAllocated = 0.0;
            double totalSpentInBudgets = 0.0;

            for (Budget budget : displayedBudgets) {
                totalAllocated += budget.getMonthlyLimit();
                totalSpentInBudgets += budget.getSpentAmount();
                tableModel.addRow(new Object[]{
                        budget.getBudgetId(),
                        budget.getCategoryName(),
                        budget.getMonthYear(),
                        CurrencyFormatter.formatRinggit(budget.getMonthlyLimit()),
                        CurrencyFormatter.formatRinggit(budget.getSpentAmount()),
                        CurrencyFormatter.formatRinggit(budget.getRemainingAmount()),
                        CurrencyFormatter.formatPercentage(budget.getUsagePercentage()),
                        budget.getAlertStatus()
                });
            }

            summaryLabel.setText("Budgets Set: " + displayedBudgets.size()
                    + "  |  Total Allocated: " + CurrencyFormatter.formatRinggit(totalAllocated)
                    + "  |  Total Spent: " + CurrencyFormatter.formatRinggit(totalSpentInBudgets));
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Error loading budgets:\n" + exception.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private Budget getSelectedBudget() {
        int viewRowIndex = budgetTable.getSelectedRow();
        if (viewRowIndex < 0) {
            return null;
        }
        int modelRowIndex = budgetTable.convertRowIndexToModel(viewRowIndex);
        int budgetId = (int) tableModel.getValueAt(modelRowIndex, 0);
        for (Budget budget : displayedBudgets) {
            if (budget.getBudgetId() == budgetId) {
                return budget;
            }
        }
        return null;
    }

    private void handleAutoSuggestBudgets() {
        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Generate smart student category budgets for " + selectedMonthYear + "\n"
                        + "based on your Monthly Allowance ("
                        + CurrencyFormatter.formatRinggit(currentUser.getMonthlyAllowance()) + ")?\n"
                        + "Reserves 5% as an emergency buffer.",
                "Auto-Suggest Monthly Budgets",
                JOptionPane.YES_NO_OPTION);

        if (confirmation == JOptionPane.YES_OPTION) {
            try {
                int createdCount = budgetController.autoSuggestBudgets(
                        currentUser.getUserId(),
                        selectedMonthYear,
                        currentUser.getMonthlyAllowance());
                onDataChanged.run();
                JOptionPane.showMessageDialog(
                        this,
                        "Applied smart suggested budgets for " + createdCount + " categories.",
                        "Auto-Suggest Complete",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception exception) {
                JOptionPane.showMessageDialog(
                        this,
                        "Could not auto-suggest budgets:\n" + exception.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void handleAddBudget() {
        Frame ownerFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        BudgetDialog dialog = new BudgetDialog(ownerFrame, expenseCategories, selectedMonthYear, null);
        dialog.setVisible(true);

        if (dialog.getSelectedCategoryId() != null && dialog.getEnteredMonthlyLimit() != null) {
            try {
                budgetController.saveBudget(
                        currentUser.getUserId(),
                        dialog.getSelectedCategoryId(),
                        selectedMonthYear,
                        dialog.getEnteredMonthlyLimit());
                onDataChanged.run();
            } catch (Exception exception) {
                JOptionPane.showMessageDialog(
                        this,
                        "Could not save budget:\n" + exception.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void handleEditSelected() {
        Budget selectedBudget = getSelectedBudget();
        if (selectedBudget == null) {
            JOptionPane.showMessageDialog(this, "Please select a budget row to edit.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Frame ownerFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        BudgetDialog dialog = new BudgetDialog(ownerFrame, expenseCategories, selectedMonthYear, selectedBudget);
        dialog.setVisible(true);

        if (dialog.getEnteredMonthlyLimit() != null) {
            try {
                budgetController.updateBudgetLimit(
                        selectedBudget.getBudgetId(),
                        currentUser.getUserId(),
                        dialog.getEnteredMonthlyLimit());
                onDataChanged.run();
            } catch (Exception exception) {
                JOptionPane.showMessageDialog(
                        this,
                        "Could not update budget limit:\n" + exception.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void handleSoftDeleteSelected() {
        Budget selectedBudget = getSelectedBudget();
        if (selectedBudget == null) {
            JOptionPane.showMessageDialog(this, "Please select a budget row to move to Trash.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Move budget for '" + selectedBudget.getCategoryName() + "' (" + selectedBudget.getMonthYear()
                        + ") to Recycle Bin (Soft Delete)?",
                "Confirm Soft Delete",
                JOptionPane.YES_NO_OPTION);

        if (confirmation == JOptionPane.YES_OPTION) {
            try {
                budgetController.softDeleteBudget(selectedBudget.getBudgetId(), currentUser.getUserId());
                onDataChanged.run();
            } catch (SQLException exception) {
                JOptionPane.showMessageDialog(
                        this,
                        "Could not soft-delete budget:\n" + exception.getMessage(),
                        "Database Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
