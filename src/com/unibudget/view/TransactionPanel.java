package com.unibudget.view;

import com.unibudget.controller.CategoryController;
import com.unibudget.controller.TransactionController;
import com.unibudget.model.Category;
import com.unibudget.model.Transaction;
import com.unibudget.model.User;
import com.unibudget.util.CsvExporter;
import com.unibudget.util.CurrencyFormatter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Displays active transactions with keyword search, category/type filtering,
 * add/edit dialogs, and soft delete actions.
 */
public class TransactionPanel extends JPanel implements RefreshableView {

    private static final String[] TABLE_COLUMNS = {
            "ID", "Date", "Title", "Category", "Type", "Method", "Amount", "Notes"
    };

    private final User currentUser;
    private final TransactionController transactionController;
    private final Runnable onDataChanged;

    private String selectedMonthYear;
    private List<Category> availableCategories = new ArrayList<>();
    private List<Transaction> displayedTransactions = new ArrayList<>();

    private JTextField searchField;
    private JComboBox<Category> categoryFilterComboBox;
    private JComboBox<String> typeFilterComboBox;
    private JComboBox<String> paymentMethodFilterComboBox;
    private DefaultTableModel tableModel;
    private JTable transactionTable;
    private JLabel summaryLabel;

    public TransactionPanel(
            User currentUser,
            TransactionController transactionController,
            String initialMonthYear,
            Runnable onDataChanged) {
        this.currentUser = currentUser;
        this.transactionController = transactionController;
        this.selectedMonthYear = initialMonthYear;
        this.onDataChanged = onDataChanged;
        initializeUserInterface();
        loadCategoriesIntoFilter();
        refreshData(initialMonthYear);
    }

    private void initializeUserInterface() {
        setLayout(new BorderLayout(0, 12));
        setBackground(ThemePalette.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        add(createSearchFilterBar(), BorderLayout.NORTH);
        add(createTablePanel(), BorderLayout.CENTER);
        add(createActionBar(), BorderLayout.SOUTH);
    }

    private JPanel createSearchFilterBar() {
        JPanel filterCard = ThemePalette.createCardPanel(12);
        filterCard.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));

        searchField = new JTextField(16);
        searchField.setToolTipText("Search by title, notes, category, or payment method");
        searchField.addActionListener(event -> performSearch());

        categoryFilterComboBox = new JComboBox<>();
        typeFilterComboBox = new JComboBox<>(new String[]{"ALL", Category.TYPE_EXPENSE, Category.TYPE_INCOME});
        paymentMethodFilterComboBox = new JComboBox<>(
                new String[]{"ALL", "DuitNow QR", "Cash", "Debit Card", "E-Wallet", "Bank Transfer"});

        JButton searchButton = ThemePalette.createPrimaryButton("Search");
        searchButton.addActionListener(event -> performSearch());

        JButton resetButton = new JButton("Reset");
        resetButton.addActionListener(event -> {
            searchField.setText("");
            if (categoryFilterComboBox.getItemCount() > 0) {
                categoryFilterComboBox.setSelectedIndex(0);
            }
            typeFilterComboBox.setSelectedIndex(0);
            paymentMethodFilterComboBox.setSelectedIndex(0);
            performSearch();
        });

        filterCard.add(new JLabel("Keyword:"));
        filterCard.add(searchField);
        filterCard.add(new JLabel("Category:"));
        filterCard.add(categoryFilterComboBox);
        filterCard.add(new JLabel("Type:"));
        filterCard.add(typeFilterComboBox);
        filterCard.add(new JLabel("Method:"));
        filterCard.add(paymentMethodFilterComboBox);
        filterCard.add(searchButton);
        filterCard.add(resetButton);
        return filterCard;
    }

    private JPanel createTablePanel() {
        JPanel tableCard = ThemePalette.createCardPanel(8);
        tableCard.setLayout(new BorderLayout());

        tableModel = new DefaultTableModel(TABLE_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };

        transactionTable = new JTable(tableModel);
        transactionTable.setRowHeight(28);
        transactionTable.setFont(ThemePalette.BODY_FONT);
        transactionTable.getTableHeader().setFont(ThemePalette.BOLD_BODY_FONT);
        transactionTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        transactionTable.setAutoCreateRowSorter(true);

        transactionTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        transactionTable.getColumnModel().getColumn(1).setPreferredWidth(95);
        transactionTable.getColumnModel().getColumn(2).setPreferredWidth(210);
        transactionTable.getColumnModel().getColumn(3).setPreferredWidth(135);
        transactionTable.getColumnModel().getColumn(4).setPreferredWidth(80);
        transactionTable.getColumnModel().getColumn(5).setPreferredWidth(100);
        transactionTable.getColumnModel().getColumn(6).setPreferredWidth(105);
        transactionTable.getColumnModel().getColumn(7).setPreferredWidth(200);

        transactionTable.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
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
                if (!isSelected) {
                    String typeValue = String.valueOf(table.getValueAt(rowIndex, 4));
                    if (Category.TYPE_INCOME.equals(typeValue)) {
                        setForeground(ThemePalette.SUCCESS);
                    } else {
                        setForeground(ThemePalette.DANGER);
                    }
                }
                return component;
            }
        });

        transactionTable.setToolTipText("Double-click a row to edit, or press Delete to move it to Recycle Bin");
        transactionTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && transactionTable.getSelectedRow() >= 0) {
                    handleEditSelected();
                }
            }
        });
        transactionTable.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent event) {
                if (event.getKeyCode() == KeyEvent.VK_DELETE && transactionTable.getSelectedRow() >= 0) {
                    handleSoftDeleteSelected();
                }
            }
        });

        tableCard.add(new JScrollPane(transactionTable), BorderLayout.CENTER);
        return tableCard;
    }

    private JPanel createActionBar() {
        JPanel actionPanel = new JPanel(new BorderLayout());
        actionPanel.setOpaque(false);

        summaryLabel = new JLabel("Showing 0 transactions");
        summaryLabel.setFont(ThemePalette.BOLD_BODY_FONT);
        summaryLabel.setForeground(ThemePalette.TEXT_MUTED);

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonsPanel.setOpaque(false);

        JButton categoriesButton = new JButton("Categories...");
        categoriesButton.setFocusPainted(false);
        categoriesButton.addActionListener(event -> handleManageCategories());

        JButton exportCsvButton = new JButton("Export CSV");
        exportCsvButton.setFocusPainted(false);
        exportCsvButton.addActionListener(event -> handleExportCsv());

        JButton addButton = ThemePalette.createSuccessButton("+ Add Transaction");
        addButton.addActionListener(event -> handleAddTransaction());

        JButton editButton = ThemePalette.createPrimaryButton("Edit Selected");
        editButton.addActionListener(event -> handleEditSelected());

        JButton softDeleteButton = ThemePalette.createDangerButton("Soft Delete");
        softDeleteButton.addActionListener(event -> handleSoftDeleteSelected());

        buttonsPanel.add(categoriesButton);
        buttonsPanel.add(exportCsvButton);
        buttonsPanel.add(addButton);
        buttonsPanel.add(editButton);
        buttonsPanel.add(softDeleteButton);

        actionPanel.add(summaryLabel, BorderLayout.WEST);
        actionPanel.add(buttonsPanel, BorderLayout.EAST);
        return actionPanel;
    }

    private void loadCategoriesIntoFilter() {
        try {
            Category previouslySelected = (Category) categoryFilterComboBox.getSelectedItem();
            int previousCategoryId = previouslySelected != null ? previouslySelected.getCategoryId() : 0;

            availableCategories = transactionController.getAllActiveCategories();
            categoryFilterComboBox.removeAllItems();
            categoryFilterComboBox.addItem(new Category(0, "All Categories", "", ""));
            for (Category category : availableCategories) {
                categoryFilterComboBox.addItem(category);
                if (category.getCategoryId() == previousCategoryId) {
                    categoryFilterComboBox.setSelectedItem(category);
                }
            }
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Could not load categories:\n" + exception.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void refreshData(String monthYear) {
        this.selectedMonthYear = monthYear;
        loadCategoriesIntoFilter();
        performSearch();
    }

    private void performSearch() {
        String keyword = searchField.getText();
        Category selectedCategory = (Category) categoryFilterComboBox.getSelectedItem();
        Integer categoryId = (selectedCategory != null && selectedCategory.getCategoryId() > 0)
                ? selectedCategory.getCategoryId()
                : null;
        String categoryType = (String) typeFilterComboBox.getSelectedItem();
        String paymentMethod = (String) paymentMethodFilterComboBox.getSelectedItem();

        try {
            displayedTransactions = transactionController.searchActiveTransactions(
                    currentUser.getUserId(),
                    selectedMonthYear,
                    keyword,
                    categoryId,
                    categoryType,
                    paymentMethod);

            tableModel.setRowCount(0);
            double filteredExpenseTotal = 0.0;
            double filteredIncomeTotal = 0.0;

            for (Transaction transaction : displayedTransactions) {
                boolean isIncome = Category.TYPE_INCOME.equals(transaction.getCategoryType());
                if (isIncome) {
                    filteredIncomeTotal += transaction.getAmount();
                } else {
                    filteredExpenseTotal += transaction.getAmount();
                }

                String signedAmount = (isIncome ? "+ " : "- ") + CurrencyFormatter.formatRinggit(transaction.getAmount());
                tableModel.addRow(new Object[]{
                        transaction.getTransactionId(),
                        transaction.getTransactionDate() != null ? transaction.getTransactionDate().toString() : "",
                        transaction.getTitle(),
                        transaction.getCategoryName(),
                        transaction.getCategoryType(),
                        transaction.getPaymentMethod(),
                        signedAmount,
                        transaction.getNotes() == null ? "" : transaction.getNotes()
                });
            }

            summaryLabel.setText("Showing " + displayedTransactions.size() + " record(s)  |  Expenses: "
                    + CurrencyFormatter.formatRinggit(filteredExpenseTotal)
                    + "  |  Extra Income: " + CurrencyFormatter.formatRinggit(filteredIncomeTotal));
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Error loading transactions:\n" + exception.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private Transaction getSelectedTransaction() {
        int viewRowIndex = transactionTable.getSelectedRow();
        if (viewRowIndex < 0) {
            return null;
        }
        int modelRowIndex = transactionTable.convertRowIndexToModel(viewRowIndex);
        int transactionId = (int) tableModel.getValueAt(modelRowIndex, 0);
        for (Transaction transaction : displayedTransactions) {
            if (transaction.getTransactionId() == transactionId) {
                return transaction;
            }
        }
        return null;
    }

    private void handleManageCategories() {
        Frame ownerFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        CategoryDialog dialog = new CategoryDialog(ownerFrame, new CategoryController());
        dialog.setVisible(true);
        if (dialog.wereCategoriesModified()) {
            onDataChanged.run();
        }
    }

    private void handleExportCsv() {
        if (displayedTransactions.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "There are no transactions in the current view to export.",
                    "Nothing to Export",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Export Filtered Transactions (CSV)");
        fileChooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        fileChooser.setSelectedFile(new File("UniBudget_Transactions_" + selectedMonthYear + ".csv"));

        if (fileChooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File targetFile = fileChooser.getSelectedFile();
        if (!targetFile.getName().toLowerCase().endsWith(".csv")) {
            targetFile = new File(targetFile.getAbsolutePath() + ".csv");
        }

        try {
            CsvExporter.exportTransactions(targetFile, displayedTransactions);
            JOptionPane.showMessageDialog(
                    this,
                    "Exported " + displayedTransactions.size() + " transaction(s) to:\n" + targetFile.getAbsolutePath(),
                    "CSV Export Complete",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Failed to export CSV:\n" + exception.getMessage(),
                    "Export Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleAddTransaction() {
        Frame ownerFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        TransactionDialog dialog = new TransactionDialog(ownerFrame, currentUser.getUserId(), availableCategories, null);
        dialog.setVisible(true);

        Transaction createdTransaction = dialog.getSavedTransaction();
        if (createdTransaction != null) {
            try {
                transactionController.addTransaction(createdTransaction);
                onDataChanged.run();
            } catch (Exception exception) {
                JOptionPane.showMessageDialog(
                        this,
                        "Could not add transaction:\n" + exception.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void handleEditSelected() {
        Transaction selectedTransaction = getSelectedTransaction();
        if (selectedTransaction == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a transaction row to edit.",
                    "No Selection",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Frame ownerFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        TransactionDialog dialog = new TransactionDialog(
                ownerFrame,
                currentUser.getUserId(),
                availableCategories,
                selectedTransaction);
        dialog.setVisible(true);

        Transaction updatedTransaction = dialog.getSavedTransaction();
        if (updatedTransaction != null) {
            try {
                transactionController.updateTransaction(updatedTransaction);
                onDataChanged.run();
            } catch (Exception exception) {
                JOptionPane.showMessageDialog(
                        this,
                        "Could not update transaction:\n" + exception.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void handleSoftDeleteSelected() {
        Transaction selectedTransaction = getSelectedTransaction();
        if (selectedTransaction == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a transaction row to move to Trash.",
                    "No Selection",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Move '" + selectedTransaction.getTitle() + "' to Recycle Bin (Soft Delete)?\n"
                        + "You can restore it anytime from the Trash tab.",
                "Confirm Soft Delete",
                JOptionPane.YES_NO_OPTION);

        if (confirmation == JOptionPane.YES_OPTION) {
            try {
                transactionController.softDeleteTransaction(
                        selectedTransaction.getTransactionId(),
                        currentUser.getUserId());
                onDataChanged.run();
            } catch (SQLException exception) {
                JOptionPane.showMessageDialog(
                        this,
                        "Could not soft-delete transaction:\n" + exception.getMessage(),
                        "Database Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
