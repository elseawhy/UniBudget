package com.unibudget.view;

import com.unibudget.model.Category;
import com.unibudget.model.Transaction;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Modal dialog for creating or editing a student financial transaction.
 */
public class TransactionDialog extends JDialog {

    private static final String[] PAYMENT_METHODS = {
            "DuitNow QR", "Cash", "Debit Card", "E-Wallet", "Bank Transfer"
    };

    private final Transaction existingTransaction;
    private final int userId;

    private JTextField titleField;
    private JComboBox<Category> categoryComboBox;
    private JTextField amountField;
    private JTextField dateField;
    private JComboBox<String> paymentMethodComboBox;
    private JTextField notesField;

    private Transaction savedTransaction;

    public TransactionDialog(
            Frame owner,
            int userId,
            List<Category> categories,
            Transaction existingTransaction) {
        super(owner, existingTransaction == null ? "Add Transaction" : "Edit Transaction", true);
        this.userId = userId;
        this.existingTransaction = existingTransaction;
        initializeUserInterface(categories);
    }

    private void initializeUserInterface(List<Category> categories) {
        setLayout(new BorderLayout(0, 12));
        setResizable(false);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(18, 20, 8, 20));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(6, 6, 6, 6);

        titleField = new JTextField(24);
        categoryComboBox = new JComboBox<>(categories.toArray(new Category[0]));
        amountField = new JTextField(24);
        dateField = new JTextField(LocalDate.now().toString(), 24);
        paymentMethodComboBox = new JComboBox<>(PAYMENT_METHODS);
        notesField = new JTextField(24);

        if (existingTransaction != null) {
            populateExistingValues(categories);
        }

        addRow(formPanel, constraints, 0, "Title:", titleField);
        addRow(formPanel, constraints, 1, "Category:", categoryComboBox);
        addRow(formPanel, constraints, 2, "Amount (RM):", amountField);
        addRow(formPanel, constraints, 3, "Date (YYYY-MM-DD):", dateField);
        addRow(formPanel, constraints, 4, "Payment Method:", paymentMethodComboBox);
        addRow(formPanel, constraints, 5, "Notes (optional):", notesField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(0, 12, 8, 12));

        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(event -> dispose());

        JButton saveButton = ThemePalette.createPrimaryButton(
                existingTransaction == null ? "Add Transaction" : "Save Changes");
        saveButton.addActionListener(event -> handleSave());

        buttonPanel.add(cancelButton);
        buttonPanel.add(saveButton);

        add(formPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(saveButton);
        pack();
        setLocationRelativeTo(getOwner());
    }

    private void populateExistingValues(List<Category> categories) {
        titleField.setText(existingTransaction.getTitle());
        amountField.setText(String.format("%.2f", existingTransaction.getAmount()));
        if (existingTransaction.getTransactionDate() != null) {
            dateField.setText(existingTransaction.getTransactionDate().toString());
        }
        notesField.setText(existingTransaction.getNotes() == null ? "" : existingTransaction.getNotes());
        paymentMethodComboBox.setSelectedItem(existingTransaction.getPaymentMethod());

        for (int index = 0; index < categories.size(); index++) {
            if (categories.get(index).getCategoryId() == existingTransaction.getCategoryId()) {
                categoryComboBox.setSelectedIndex(index);
                break;
            }
        }
    }

    private void addRow(
            JPanel panel,
            GridBagConstraints constraints,
            int rowIndex,
            String labelText,
            javax.swing.JComponent component) {
        constraints.gridx = 0;
        constraints.gridy = rowIndex;
        constraints.weightx = 0.0;
        panel.add(new JLabel(labelText), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        panel.add(component, constraints);
    }

    private void handleSave() {
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a transaction title.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Category selectedCategory = (Category) categoryComboBox.getSelectedItem();
        if (selectedCategory == null) {
            JOptionPane.showMessageDialog(this, "Please select a category.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountField.getText().trim());
            if (amount <= 0.0) {
                throw new NumberFormatException("Amount must be positive");
            }
        } catch (NumberFormatException exception) {
            JOptionPane.showMessageDialog(this, "Please enter a valid positive amount (e.g., 12.50).", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        LocalDate transactionDate;
        try {
            transactionDate = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException exception) {
            JOptionPane.showMessageDialog(this, "Please enter a valid date in YYYY-MM-DD format.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Transaction result = existingTransaction != null ? existingTransaction : new Transaction();
        result.setUserId(userId);
        result.setCategoryId(selectedCategory.getCategoryId());
        result.setCategoryName(selectedCategory.getCategoryName());
        result.setCategoryType(selectedCategory.getCategoryType());
        result.setTitle(title);
        result.setAmount(amount);
        result.setTransactionDate(transactionDate);
        result.setPaymentMethod((String) paymentMethodComboBox.getSelectedItem());
        result.setNotes(notesField.getText().trim());

        this.savedTransaction = result;
        dispose();
    }

    public Transaction getSavedTransaction() {
        return savedTransaction;
    }
}
