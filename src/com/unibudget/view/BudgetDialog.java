package com.unibudget.view;

import com.unibudget.model.Budget;
import com.unibudget.model.Category;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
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
 * Modal dialog for creating or editing a monthly category budget limit.
 */
public class BudgetDialog extends JDialog {

    private final Budget existingBudget;
    private final String monthYear;

    private JComboBox<Category> categoryComboBox;
    private JTextField limitField;

    private Integer selectedCategoryId;
    private Double enteredMonthlyLimit;

    public BudgetDialog(
            Frame owner,
            List<Category> expenseCategories,
            String monthYear,
            Budget existingBudget) {
        super(owner, existingBudget == null ? "Set Category Budget" : "Edit Category Budget", true);
        this.existingBudget = existingBudget;
        this.monthYear = monthYear;
        initializeUserInterface(expenseCategories);
    }

    private void initializeUserInterface(List<Category> expenseCategories) {
        setLayout(new BorderLayout(0, 12));
        setResizable(false);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(18, 20, 8, 20));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(6, 6, 6, 6);

        JLabel monthLabel = new JLabel(monthYear);
        monthLabel.setFont(ThemePalette.BOLD_BODY_FONT);

        categoryComboBox = new JComboBox<>(expenseCategories.toArray(new Category[0]));
        limitField = new JTextField(18);

        if (existingBudget != null) {
            limitField.setText(String.format("%.2f", existingBudget.getMonthlyLimit()));
            for (int index = 0; index < expenseCategories.size(); index++) {
                if (expenseCategories.get(index).getCategoryId() == existingBudget.getCategoryId()) {
                    categoryComboBox.setSelectedIndex(index);
                    break;
                }
            }
            categoryComboBox.setEnabled(false);
        }

        constraints.gridx = 0;
        constraints.gridy = 0;
        formPanel.add(new JLabel("Month:"), constraints);
        constraints.gridx = 1;
        formPanel.add(monthLabel, constraints);

        constraints.gridx = 0;
        constraints.gridy = 1;
        formPanel.add(new JLabel("Expense Category:"), constraints);
        constraints.gridx = 1;
        formPanel.add(categoryComboBox, constraints);

        constraints.gridx = 0;
        constraints.gridy = 2;
        formPanel.add(new JLabel("Monthly Limit (RM):"), constraints);
        constraints.gridx = 1;
        formPanel.add(limitField, constraints);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(0, 12, 8, 12));

        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(event -> dispose());

        JButton saveButton = ThemePalette.createPrimaryButton(
                existingBudget == null ? "Save Budget" : "Update Limit");
        saveButton.addActionListener(event -> handleSave());

        buttonPanel.add(cancelButton);
        buttonPanel.add(saveButton);

        add(formPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(saveButton);
        pack();
        setLocationRelativeTo(getOwner());
    }

    private void handleSave() {
        Category selectedCategory = (Category) categoryComboBox.getSelectedItem();
        if (selectedCategory == null) {
            JOptionPane.showMessageDialog(this, "Please select an expense category.", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double parsedLimit;
        try {
            parsedLimit = Double.parseDouble(limitField.getText().trim());
            if (parsedLimit <= 0.0) {
                throw new NumberFormatException("Limit must be positive");
            }
        } catch (NumberFormatException exception) {
            JOptionPane.showMessageDialog(this, "Please enter a valid positive amount (e.g., 300.00).", "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        this.selectedCategoryId = selectedCategory.getCategoryId();
        this.enteredMonthlyLimit = parsedLimit;
        dispose();
    }

    public Integer getSelectedCategoryId() {
        return selectedCategoryId;
    }

    public Double getEnteredMonthlyLimit() {
        return enteredMonthlyLimit;
    }
}
