package com.unibudget.view;

import com.unibudget.controller.CategoryController;
import com.unibudget.model.Category;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * Modal dialog allowing students to view, add, and soft-delete custom categories.
 */
public class CategoryDialog extends JDialog {

    private final CategoryController categoryController;

    private DefaultTableModel tableModel;
    private JTable categoryTable;
    private JTextField nameField;
    private JComboBox<String> typeComboBox;
    private JTextField descriptionField;
    private boolean categoriesModified;

    public CategoryDialog(Frame owner, CategoryController categoryController) {
        super(owner, "Manage Categories", true);
        this.categoryController = categoryController;
        initializeUserInterface();
        loadCategories();
    }

    private void initializeUserInterface() {
        setLayout(new BorderLayout(0, 12));
        setMinimumSize(new Dimension(600, 440));
        getContentPane().setBackground(ThemePalette.BACKGROUND);

        JPanel contentPanel = new JPanel(new BorderLayout(0, 12));
        contentPanel.setBackground(ThemePalette.BACKGROUND);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));

        contentPanel.add(createAddFormPanel(), BorderLayout.NORTH);
        contentPanel.add(createTablePanel(), BorderLayout.CENTER);

        JPanel footerPanel = new JPanel(new BorderLayout());
        footerPanel.setBackground(ThemePalette.BACKGROUND);
        footerPanel.setBorder(BorderFactory.createEmptyBorder(0, 16, 12, 16));

        JButton softDeleteButton = ThemePalette.createDangerButton("Soft Delete Selected");
        softDeleteButton.addActionListener(event -> handleSoftDelete());

        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(event -> dispose());

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftActions.setOpaque(false);
        leftActions.add(softDeleteButton);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightActions.setOpaque(false);
        rightActions.add(closeButton);

        footerPanel.add(leftActions, BorderLayout.WEST);
        footerPanel.add(rightActions, BorderLayout.EAST);

        add(contentPanel, BorderLayout.CENTER);
        add(footerPanel, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(getOwner());
    }

    private JPanel createAddFormPanel() {
        JPanel formCard = ThemePalette.createCardPanel(12);
        formCard.setLayout(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(4, 6, 4, 6);

        nameField = new JTextField(16);
        typeComboBox = new JComboBox<>(new String[]{Category.TYPE_EXPENSE, Category.TYPE_INCOME});
        descriptionField = new JTextField(20);
        JButton addButton = ThemePalette.createSuccessButton("+ Add Category");
        addButton.addActionListener(event -> handleAddCategory());

        constraints.gridx = 0;
        constraints.gridy = 0;
        formCard.add(new JLabel("Name:"), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1.0;
        formCard.add(nameField, constraints);

        constraints.gridx = 2;
        constraints.weightx = 0.0;
        formCard.add(new JLabel("Type:"), constraints);
        constraints.gridx = 3;
        formCard.add(typeComboBox, constraints);

        constraints.gridx = 0;
        constraints.gridy = 1;
        formCard.add(new JLabel("Description:"), constraints);
        constraints.gridx = 1;
        constraints.gridwidth = 2;
        constraints.weightx = 1.0;
        formCard.add(descriptionField, constraints);

        constraints.gridx = 3;
        constraints.gridwidth = 1;
        constraints.weightx = 0.0;
        formCard.add(addButton, constraints);
        return formCard;
    }

    private JPanel createTablePanel() {
        JPanel tableCard = ThemePalette.createCardPanel(8);
        tableCard.setLayout(new BorderLayout());

        tableModel = new DefaultTableModel(new String[]{"ID", "Category Name", "Type", "Description"}, 0) {
            @Override
            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return false;
            }
        };

        categoryTable = new JTable(tableModel);
        categoryTable.setRowHeight(26);
        categoryTable.setFont(ThemePalette.BODY_FONT);
        categoryTable.getTableHeader().setFont(ThemePalette.BOLD_BODY_FONT);
        categoryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        tableCard.add(new JScrollPane(categoryTable), BorderLayout.CENTER);
        return tableCard;
    }

    private void loadCategories() {
        try {
            List<Category> categories = categoryController.getActiveCategories();
            tableModel.setRowCount(0);
            for (Category category : categories) {
                tableModel.addRow(new Object[]{
                        category.getCategoryId(),
                        category.getCategoryName(),
                        category.getCategoryType(),
                        category.getDescription() == null ? "" : category.getDescription()
                });
            }
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this, "Could not load categories:\n" + exception.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleAddCategory() {
        try {
            categoryController.addCategory(
                    nameField.getText(),
                    (String) typeComboBox.getSelectedItem(),
                    descriptionField.getText());
            nameField.setText("");
            descriptionField.setText("");
            categoriesModified = true;
            loadCategories();
        } catch (Exception exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void handleSoftDelete() {
        int selectedRow = categoryTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a category to soft delete.", "No Selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int categoryId = (int) tableModel.getValueAt(selectedRow, 0);
        String categoryName = String.valueOf(tableModel.getValueAt(selectedRow, 1));
        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Move category '" + categoryName + "' to Recycle Bin (Soft Delete)?",
                "Confirm Soft Delete",
                JOptionPane.YES_NO_OPTION);
        if (confirmation == JOptionPane.YES_OPTION) {
            try {
                categoryController.softDeleteCategory(categoryId);
                categoriesModified = true;
                loadCategories();
            } catch (SQLException exception) {
                JOptionPane.showMessageDialog(this, "Could not soft delete category:\n" + exception.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    public boolean wereCategoriesModified() {
        return categoriesModified;
    }
}
