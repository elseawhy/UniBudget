package com.unibudget.view;

import com.unibudget.controller.BudgetController;
import com.unibudget.controller.CategoryController;
import com.unibudget.controller.TransactionController;
import com.unibudget.model.Budget;
import com.unibudget.model.Category;
import com.unibudget.model.Transaction;
import com.unibudget.model.User;
import com.unibudget.util.CurrencyFormatter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * Recycle Bin panel displaying soft-deleted transactions, budgets, and categories
 * with one-click Restore support.
 */
public class TrashPanel extends JPanel implements RefreshableView {

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final User currentUser;
    private final TransactionController transactionController;
    private final BudgetController budgetController;
    private final CategoryController categoryController;
    private final Runnable onDataChanged;

    private DefaultTableModel deletedTransactionsModel;
    private JTable deletedTransactionsTable;

    private DefaultTableModel deletedBudgetsModel;
    private JTable deletedBudgetsTable;

    private DefaultTableModel deletedCategoriesModel;
    private JTable deletedCategoriesTable;

    public TrashPanel(
            User currentUser,
            TransactionController transactionController,
            BudgetController budgetController,
            Runnable onDataChanged) {
        this.currentUser = currentUser;
        this.transactionController = transactionController;
        this.budgetController = budgetController;
        this.categoryController = new CategoryController();
        this.onDataChanged = onDataChanged;
        initializeUserInterface();
        refreshData(null);
    }

    private void initializeUserInterface() {
        setLayout(new BorderLayout(0, 12));
        setBackground(ThemePalette.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel headerCard = ThemePalette.createCardPanel(12);
        headerCard.setLayout(new BorderLayout());
        JLabel titleLabel = new JLabel("Recycle Bin - Soft-Deleted Records");
        titleLabel.setFont(ThemePalette.SECTION_FONT);
        titleLabel.setForeground(ThemePalette.TEXT_PRIMARY);
        JLabel subtitleLabel = new JLabel(
                "Deleted items remain archived in MariaDB (DeletionTime IS NOT NULL) and can be restored anytime.");
        subtitleLabel.setFont(ThemePalette.BODY_FONT);
        subtitleLabel.setForeground(ThemePalette.TEXT_MUTED);
        headerCard.add(titleLabel, BorderLayout.NORTH);
        headerCard.add(subtitleLabel, BorderLayout.SOUTH);

        JTabbedPane trashTabs = new JTabbedPane();
        trashTabs.setFont(ThemePalette.BOLD_BODY_FONT);
        trashTabs.addTab("Deleted Transactions", createDeletedTransactionsCard());
        trashTabs.addTab("Deleted Budgets", createDeletedBudgetsCard());
        trashTabs.addTab("Deleted Categories", createDeletedCategoriesCard());

        add(headerCard, BorderLayout.NORTH);
        add(trashTabs, BorderLayout.CENTER);
    }

    private JPanel createDeletedTransactionsCard() {
        JPanel card = ThemePalette.createCardPanel(10);
        card.setLayout(new BorderLayout(0, 8));

        JPanel topRow = createSectionBar("Soft-Deleted Transactions", "Restore Selected Transaction",
                this::handleRestoreTransaction);

        deletedTransactionsModel = createReadOnlyTableModel(
                new String[]{"ID", "Date", "Title", "Category", "Amount", "Deleted At"});
        deletedTransactionsTable = createStyledTable(deletedTransactionsModel);

        card.add(topRow, BorderLayout.NORTH);
        card.add(new JScrollPane(deletedTransactionsTable), BorderLayout.CENTER);
        return card;
    }

    private JPanel createDeletedBudgetsCard() {
        JPanel card = ThemePalette.createCardPanel(10);
        card.setLayout(new BorderLayout(0, 8));

        JPanel topRow = createSectionBar("Soft-Deleted Budgets", "Restore Selected Budget",
                this::handleRestoreBudget);

        deletedBudgetsModel = createReadOnlyTableModel(
                new String[]{"ID", "Category", "Month", "Monthly Limit", "Deleted At"});
        deletedBudgetsTable = createStyledTable(deletedBudgetsModel);

        card.add(topRow, BorderLayout.NORTH);
        card.add(new JScrollPane(deletedBudgetsTable), BorderLayout.CENTER);
        return card;
    }

    private JPanel createDeletedCategoriesCard() {
        JPanel card = ThemePalette.createCardPanel(10);
        card.setLayout(new BorderLayout(0, 8));

        JPanel topRow = createSectionBar("Soft-Deleted Categories", "Restore Selected Category",
                this::handleRestoreCategory);

        deletedCategoriesModel = createReadOnlyTableModel(
                new String[]{"ID", "Category Name", "Type", "Description", "Deleted At"});
        deletedCategoriesTable = createStyledTable(deletedCategoriesModel);

        card.add(topRow, BorderLayout.NORTH);
        card.add(new JScrollPane(deletedCategoriesTable), BorderLayout.CENTER);
        return card;
    }

    private JPanel createSectionBar(String titleText, String buttonText, Runnable action) {
        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);

        JLabel sectionLabel = new JLabel(titleText);
        sectionLabel.setFont(ThemePalette.BOLD_BODY_FONT);

        JButton restoreButton = ThemePalette.createSuccessButton(buttonText);
        restoreButton.addActionListener(event -> action.run());

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightPanel.setOpaque(false);
        rightPanel.add(restoreButton);

        topRow.add(sectionLabel, BorderLayout.WEST);
        topRow.add(rightPanel, BorderLayout.EAST);
        return topRow;
    }

    private DefaultTableModel createReadOnlyTableModel(String[] columnNames) {
        return new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };
    }

    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setFont(ThemePalette.BODY_FONT);
        table.getTableHeader().setFont(ThemePalette.BOLD_BODY_FONT);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return table;
    }

    @Override
    public void refreshData(String monthYear) {
        try {
            List<Transaction> deletedTransactions = transactionController.getDeletedTransactions(currentUser.getUserId());
            deletedTransactionsModel.setRowCount(0);
            for (Transaction transaction : deletedTransactions) {
                deletedTransactionsModel.addRow(new Object[]{
                        transaction.getTransactionId(),
                        transaction.getTransactionDate() != null ? transaction.getTransactionDate().toString() : "",
                        transaction.getTitle(),
                        transaction.getCategoryName(),
                        CurrencyFormatter.formatRinggit(transaction.getAmount()),
                        transaction.getDeletionTime() != null ? transaction.getDeletionTime().format(TIMESTAMP_FORMATTER) : "-"
                });
            }

            List<Budget> deletedBudgets = budgetController.getDeletedBudgets(currentUser.getUserId());
            deletedBudgetsModel.setRowCount(0);
            for (Budget budget : deletedBudgets) {
                deletedBudgetsModel.addRow(new Object[]{
                        budget.getBudgetId(),
                        budget.getCategoryName(),
                        budget.getMonthYear(),
                        CurrencyFormatter.formatRinggit(budget.getMonthlyLimit()),
                        budget.getDeletionTime() != null ? budget.getDeletionTime().format(TIMESTAMP_FORMATTER) : "-"
                });
            }

            List<Category> deletedCategories = categoryController.getDeletedCategories();
            deletedCategoriesModel.setRowCount(0);
            for (Category category : deletedCategories) {
                deletedCategoriesModel.addRow(new Object[]{
                        category.getCategoryId(),
                        category.getCategoryName(),
                        category.getCategoryType(),
                        category.getDescription() == null ? "" : category.getDescription(),
                        category.getDeletionTime() != null ? category.getDeletionTime().format(TIMESTAMP_FORMATTER) : "-"
                });
            }
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Error loading Recycle Bin:\n" + exception.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleRestoreTransaction() {
        int selectedRow = deletedTransactionsTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a soft-deleted transaction to restore.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int transactionId = (int) deletedTransactionsModel.getValueAt(selectedRow, 0);
        try {
            transactionController.restoreTransaction(transactionId, currentUser.getUserId());
            onDataChanged.run();
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this, "Could not restore transaction:\n" + exception.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleRestoreBudget() {
        int selectedRow = deletedBudgetsTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a soft-deleted budget to restore.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int budgetId = (int) deletedBudgetsModel.getValueAt(selectedRow, 0);
        try {
            budgetController.restoreBudget(budgetId, currentUser.getUserId());
            onDataChanged.run();
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this, "Could not restore budget:\n" + exception.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleRestoreCategory() {
        int selectedRow = deletedCategoriesTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a soft-deleted category to restore.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int categoryId = (int) deletedCategoriesModel.getValueAt(selectedRow, 0);
        try {
            categoryController.restoreCategory(categoryId);
            onDataChanged.run();
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this, "Could not restore category:\n" + exception.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
