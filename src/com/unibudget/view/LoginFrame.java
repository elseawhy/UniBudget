package com.unibudget.view;

import com.unibudget.controller.AuthController;
import com.unibudget.model.User;
import com.unibudget.util.ValidationException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * Authentication window allowing students to log in or register a new UniBudget account.
 */
public class LoginFrame extends JFrame {

    private final AuthController authController;
    private final Consumer<User> onLoginSuccess;

    private JTextField loginUsernameField;
    private JPasswordField loginPasswordField;

    private JTextField registerUsernameField;
    private JPasswordField registerPasswordField;
    private JTextField registerFullNameField;
    private JTextField registerStudentIdField;
    private JTextField registerAllowanceField;

    public LoginFrame(AuthController authController, Consumer<User> onLoginSuccess) {
        this.authController = authController;
        this.onLoginSuccess = onLoginSuccess;
        initializeUserInterface();
    }

    private void initializeUserInterface() {
        setTitle("UniBudget - Student Expense & Allowance Forecaster");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(500, 470));
        setResizable(false);
        getContentPane().setBackground(ThemePalette.BACKGROUND);
        setLayout(new BorderLayout());

        add(createHeaderBanner(), BorderLayout.NORTH);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(ThemePalette.BOLD_BODY_FONT);
        tabbedPane.setBorder(BorderFactory.createEmptyBorder(14, 24, 8, 24));
        tabbedPane.addTab("Sign In", createLoginPanel());
        tabbedPane.addTab("Register Account", createRegisterPanel());
        add(tabbedPane, BorderLayout.CENTER);
        add(createFooterBar(), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
    }

    private JPanel createFooterBar() {
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 24, 8));
        footerPanel.setBackground(ThemePalette.BACKGROUND);

        JButton databaseSettingsButton = new JButton("Database Settings...");
        databaseSettingsButton.setFocusPainted(false);
        databaseSettingsButton.addActionListener(event -> {
            DatabaseSetupDialog setupDialog = new DatabaseSetupDialog(
                    this,
                    "Update your saved MariaDB connection credentials below.");
            setupDialog.setVisible(true);
        });

        footerPanel.add(databaseSettingsButton);
        return footerPanel;
    }

    private JPanel createHeaderBanner() {
        JPanel bannerPanel = new JPanel(new BorderLayout(0, 4));
        bannerPanel.setBackground(ThemePalette.PRIMARY);
        bannerPanel.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titleLabel = new JLabel("UniBudget", SwingConstants.LEFT);
        titleLabel.setFont(ThemePalette.TITLE_FONT);
        titleLabel.setForeground(Color.WHITE);

        JLabel subtitleLabel = new JLabel("Smart Student Expense Tracker & Allowance Forecaster", SwingConstants.LEFT);
        subtitleLabel.setFont(ThemePalette.SUBTITLE_FONT);
        subtitleLabel.setForeground(new Color(219, 234, 254));

        bannerPanel.add(titleLabel, BorderLayout.NORTH);
        bannerPanel.add(subtitleLabel, BorderLayout.SOUTH);
        return bannerPanel;
    }

    private JPanel createLoginPanel() {
        JPanel panel = ThemePalette.createCardPanel(22);
        panel.setLayout(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(8, 6, 8, 6);

        loginUsernameField = new JTextField(22);
        loginPasswordField = new JPasswordField(22);

        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 0.0;
        panel.add(new JLabel("Username:"), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        panel.add(loginUsernameField, constraints);

        constraints.gridx = 0;
        constraints.gridy = 1;
        constraints.weightx = 0.0;
        panel.add(new JLabel("Password:"), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        panel.add(loginPasswordField, constraints);

        JButton loginButton = ThemePalette.createPrimaryButton("Sign In");
        loginButton.addActionListener(event -> handleLogin());

        constraints.gridx = 0;
        constraints.gridy = 2;
        constraints.gridwidth = 2;
        constraints.insets = new Insets(16, 6, 8, 6);
        panel.add(loginButton, constraints);

        JLabel registerHintLabel = new JLabel(
                "New here? Switch to the Register Account tab to get started.",
                SwingConstants.CENTER);
        registerHintLabel.setFont(ThemePalette.BODY_FONT);
        registerHintLabel.setForeground(ThemePalette.TEXT_MUTED);
        constraints.gridy = 3;
        constraints.insets = new Insets(4, 6, 4, 6);
        panel.add(registerHintLabel, constraints);

        getRootPane().setDefaultButton(loginButton);
        return panel;
    }

    private JPanel createRegisterPanel() {
        JPanel panel = ThemePalette.createCardPanel(18);
        panel.setLayout(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(6, 6, 6, 6);

        registerFullNameField = new JTextField(20);
        registerStudentIdField = new JTextField(20);
        registerUsernameField = new JTextField(20);
        registerPasswordField = new JPasswordField(20);
        registerAllowanceField = new JTextField("1000.00", 20);

        addFormRow(panel, constraints, 0, "Full Name:", registerFullNameField);
        addFormRow(panel, constraints, 1, "Student ID:", registerStudentIdField);
        addFormRow(panel, constraints, 2, "Username:", registerUsernameField);
        addFormRow(panel, constraints, 3, "Password:", registerPasswordField);
        addFormRow(panel, constraints, 4, "Monthly Allowance (RM):", registerAllowanceField);

        JButton registerButton = ThemePalette.createSuccessButton("Create Student Account");
        registerButton.addActionListener(event -> handleRegister());

        constraints.gridx = 0;
        constraints.gridy = 5;
        constraints.gridwidth = 2;
        constraints.insets = new Insets(14, 6, 4, 6);
        panel.add(registerButton, constraints);

        return panel;
    }

    private void addFormRow(
            JPanel panel,
            GridBagConstraints constraints,
            int rowIndex,
            String labelText,
            JTextField field) {
        constraints.gridwidth = 1;
        constraints.gridx = 0;
        constraints.gridy = rowIndex;
        constraints.weightx = 0.0;
        panel.add(new JLabel(labelText), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        panel.add(field, constraints);
    }

    private void handleLogin() {
        String username = loginUsernameField.getText();
        String password = new String(loginPasswordField.getPassword());

        try {
            User authenticatedUser = authController.login(username, password);
            if (authenticatedUser == null) {
                JOptionPane.showMessageDialog(
                        this,
                        "Invalid username or password. Please try again.",
                        "Sign In Failed",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
            dispose();
            onLoginSuccess.accept(authenticatedUser);
        } catch (ValidationException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Database error while signing in:\n" + exception.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleRegister() {
        String fullName = registerFullNameField.getText();
        String studentId = registerStudentIdField.getText();
        String username = registerUsernameField.getText();
        String password = new String(registerPasswordField.getPassword());

        double monthlyAllowance;
        try {
            monthlyAllowance = Double.parseDouble(registerAllowanceField.getText().trim());
        } catch (NumberFormatException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please enter a valid number for Monthly Allowance.",
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            User registeredUser = authController.register(username, password, fullName, studentId, monthlyAllowance);
            JOptionPane.showMessageDialog(
                    this,
                    "Account created successfully! Welcome, " + registeredUser.getFullName() + ".",
                    "Registration Complete",
                    JOptionPane.INFORMATION_MESSAGE);
            dispose();
            onLoginSuccess.accept(registeredUser);
        } catch (ValidationException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Validation Error", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Database error while registering account:\n" + exception.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
