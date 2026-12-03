package com.unibudget.view;

import com.unibudget.controller.BudgetController;
import com.unibudget.controller.TransactionController;
import com.unibudget.model.Budget;
import com.unibudget.model.Transaction;
import com.unibudget.model.User;
import com.unibudget.util.CurrencyFormatter;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * Recycle Bin panel displaying soft-deleted transactions and budgets with one-click Restore.
 */
public class TrashPanel extends JPanel implements RefreshableView {

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final User currentUser;
    private final TransactionController transactionController;
    private final BudgetController budgetController;
    private final Runnable onDataChanged;

    private DefaultTableModel deletedTransactionsModel;
    private JTable deletedTransactionsTable;

    private DefaultTableModel deletedBudgetsModel;
    private JTable deletedBudgetsTable;

    public TrashPanel(
            User currentUser,
            TransactionController transactionController,
            BudgetController budgetController,
            Runnable onDataChanged) {
        this.currentUser = currentUser;
        this.transactionController = transactionController;
        this.budgetController = budgetController;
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

        JPanel splitTablesPanel = new JPanel(new GridLayout(2, 1, 0, 12));
        splitTablesPanel.setOpaque(false);
        splitTablesPanel.add(createDeletedTransactionsCard());
        splitTablesPanel.add(createDeletedBudgetsCard());

        add(headerCard, BorderLayout.NORTH);
        add(splitTablesPanel, BorderLayout.CENTER);
    }

    private JPanel createDeletedTransactionsCard() {
        JPanel card = ThemePalette.createCardPanel(10);
        card.setLayout(new BorderLayout(0, 8));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        JLabel sectionLabel = new JLabel("Soft-Deleted Transactions");
        sectionLabel.setFont(ThemePalette.BOLD_BODY_FONT);

        JButton restoreTransactionButton = ThemePalette.createSuccessButton("Restore Selected Transaction");
        restoreTransactionButton.addActionListener(event -> handleRestoreTransaction());

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightPanel.setOpaque(false);
        rightPanel.add(restoreTransactionButton);

        topRow.add(sectionLabel, BorderLayout.WEST);
        topRow.add(rightPanel, BorderLayout.EAST);

        deletedTransactionsModel = new DefaultTableModel(
                new String[]{"ID", "Date", "Title", "Category", "Amount", "Deleted At"}, 0) {
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };

        deletedTransactionsTable = new JTable(deletedTransactionsModel);
        deletedTransactionsTable.setRowHeight(26);
        deletedTransactionsTable.setFont(ThemePalette.BODY_FONT);
        deletedTransactionsTable.getTableHeader().setFont(ThemePalette.BOLD_BODY_FONT);
        deletedTransactionsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        card.add(topRow, BorderLayout.NORTH);
        card.add(new JScrollPane(deletedTransactionsTable), BorderLayout.CENTER);
        return card;
    }

    private JPanel createDeletedBudgetsCard() {
        JPanel card = ThemePalette.createCardPanel(10);
        card.setLayout(new BorderLayout(0, 8));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        JLabel sectionLabel = new JLabel("Soft-Deleted Budgets");
        sectionLabel.setFont(ThemePalette.BOLD_BODY_FONT);

        JButton restoreBudgetButton = ThemePalette.createSuccessButton("Restore Selected Budget");
        restoreBudgetButton.addActionListener(event -> handleRestoreBudget());

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightPanel.setOpaque(false);
        rightPanel.add(restoreBudgetButton);

        topRow.add(sectionLabel, BorderLayout.WEST);
        topRow.add(rightPanel, BorderLayout.EAST);

        deletedBudgetsModel = new DefaultTableModel(
                new String[]{"ID", "Category", "Month", "Monthly Limit", "Deleted At"}, 0) {
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };

        deletedBudgetsTable = new JTable(deletedBudgetsModel);
        deletedBudgetsTable.setRowHeight(26);
        deletedBudgetsTable.setFont(ThemePalette.BODY_FONT);
        deletedBudgetsTable.getTableHeader().setFont(ThemePalette.BOLD_BODY_FONT);
        deletedBudgetsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        card.add(topRow, BorderLayout.NORTH);
        card.add(new JScrollPane(deletedBudgetsTable), BorderLayout.CENTER);
        return card;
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
}
