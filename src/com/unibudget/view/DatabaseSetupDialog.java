package com.unibudget.view;

import com.unibudget.util.DatabaseConfig;
import com.unibudget.util.DatabaseConnection;
import com.unibudget.util.DatabaseInitializer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * GUI dialog allowing the user to configure MariaDB/MySQL connection credentials,
 * test connectivity, auto-initialize the schema, and save settings to config/database.properties.
 */
public class DatabaseSetupDialog extends JDialog {

    private final String initialNotice;

    private JTextField hostField;
    private JTextField portField;
    private JTextField databaseNameField;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JCheckBox showPasswordCheckBox;
    private JLabel statusLabel;

    private boolean savedAndConnected;

    public DatabaseSetupDialog(Frame owner, String initialNotice) {
        super(owner, "UniBudget - Database Connection Setup", true);
        this.initialNotice = initialNotice;
        initializeUserInterface();
    }

    private void initializeUserInterface() {
        setLayout(new BorderLayout());
        setMinimumSize(new Dimension(490, 420));
        setResizable(false);
        getContentPane().setBackground(ThemePalette.BACKGROUND);

        add(createHeaderBanner(), BorderLayout.NORTH);
        add(createFormCard(), BorderLayout.CENTER);
        add(createButtonBar(), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(getOwner());
    }

    private JPanel createHeaderBanner() {
        JPanel bannerPanel = new JPanel(new BorderLayout(0, 4));
        bannerPanel.setBackground(ThemePalette.PRIMARY);
        bannerPanel.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JLabel titleLabel = new JLabel("MariaDB / MySQL Connection Setup", SwingConstants.LEFT);
        titleLabel.setFont(ThemePalette.SECTION_FONT);
        titleLabel.setForeground(Color.WHITE);

        JLabel subtitleLabel = new JLabel(
                "Credentials are saved locally to " + DatabaseConfig.getConfigFilePath() + " for future launches.",
                SwingConstants.LEFT);
        subtitleLabel.setFont(ThemePalette.BODY_FONT);
        subtitleLabel.setForeground(new Color(219, 234, 254));

        bannerPanel.add(titleLabel, BorderLayout.NORTH);
        bannerPanel.add(subtitleLabel, BorderLayout.SOUTH);
        return bannerPanel;
    }

    private JPanel createFormCard() {
        JPanel wrapperPanel = new JPanel(new BorderLayout(0, 10));
        wrapperPanel.setBackground(ThemePalette.BACKGROUND);
        wrapperPanel.setBorder(BorderFactory.createEmptyBorder(14, 18, 6, 18));

        DatabaseConfig currentConfig = DatabaseConnection.getConfig();

        JPanel formCard = ThemePalette.createCardPanel(16);
        formCard.setLayout(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(6, 6, 6, 6);

        hostField = new JTextField(currentConfig.getHost(), 22);
        portField = new JTextField(currentConfig.getPort(), 22);
        databaseNameField = new JTextField(currentConfig.getDatabaseName(), 22);
        usernameField = new JTextField(currentConfig.getUsername(), 22);
        passwordField = new JPasswordField(currentConfig.getPassword(), 22);

        char defaultEchoChar = passwordField.getEchoChar();
        showPasswordCheckBox = new JCheckBox("Show password");
        showPasswordCheckBox.setOpaque(false);
        showPasswordCheckBox.addActionListener(event -> {
            if (showPasswordCheckBox.isSelected()) {
                passwordField.setEchoChar((char) 0);
            } else {
                passwordField.setEchoChar(defaultEchoChar);
            }
        });

        addRow(formCard, constraints, 0, "Host:", hostField);
        addRow(formCard, constraints, 1, "Port:", portField);
        addRow(formCard, constraints, 2, "Database Name:", databaseNameField);
        addRow(formCard, constraints, 3, "Username:", usernameField);
        addRow(formCard, constraints, 4, "Password:", passwordField);

        constraints.gridx = 1;
        constraints.gridy = 5;
        constraints.weightx = 1.0;
        constraints.insets = new Insets(0, 6, 6, 6);
        formCard.add(showPasswordCheckBox, constraints);

        statusLabel = new JLabel(
                initialNotice != null && !initialNotice.isBlank()
                        ? "<html>" + escapeHtml(initialNotice) + "</html>"
                        : "Enter your MariaDB credentials and click Save & Connect.");
        statusLabel.setFont(ThemePalette.BODY_FONT);
        statusLabel.setForeground(
                initialNotice != null && initialNotice.toLowerCase().contains("failed")
                        ? ThemePalette.DANGER
                        : ThemePalette.TEXT_MUTED);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        wrapperPanel.add(formCard, BorderLayout.CENTER);
        wrapperPanel.add(statusLabel, BorderLayout.SOUTH);
        return wrapperPanel;
    }

    private JPanel createButtonBar() {
        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        buttonBar.setBackground(ThemePalette.BACKGROUND);
        buttonBar.setBorder(BorderFactory.createEmptyBorder(0, 14, 6, 14));

        JButton testButton = new JButton("Test Connection");
        testButton.addActionListener(event -> handleTestConnection());

        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(event -> dispose());

        JButton saveAndConnectButton = ThemePalette.createPrimaryButton("Save & Connect");
        saveAndConnectButton.addActionListener(event -> handleSaveAndConnect());

        buttonBar.add(testButton);
        buttonBar.add(cancelButton);
        buttonBar.add(saveAndConnectButton);
        getRootPane().setDefaultButton(saveAndConnectButton);
        return buttonBar;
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

    private DatabaseConfig buildConfigFromInputs() {
        String host = hostField.getText().trim();
        String port = portField.getText().trim();
        String databaseName = databaseNameField.getText().trim();
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (host.isEmpty()) {
            throw new IllegalArgumentException("Host is required (e.g., localhost or 127.0.0.1).");
        }
        if (!port.matches("\\d{1,5}")) {
            throw new IllegalArgumentException("Port must be a valid number (e.g., 3306).");
        }
        if (!databaseName.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException("Database name must contain only letters, digits, and underscores.");
        }
        if (username.isEmpty()) {
            throw new IllegalArgumentException("Username is required (e.g., root).");
        }

        return DatabaseConfig.of(host, port, databaseName, username, password);
    }

    private void handleTestConnection() {
        try {
            DatabaseConfig candidateConfig = buildConfigFromInputs();
            DatabaseInitializer.testServerConnection(candidateConfig);
            setStatus("Connection successful! Ready to initialize and save.", ThemePalette.SUCCESS);
        } catch (Exception exception) {
            setStatus("Connection failed: " + exception.getMessage(), ThemePalette.DANGER);
        }
    }

    private void handleSaveAndConnect() {
        try {
            DatabaseConfig candidateConfig = buildConfigFromInputs();
            DatabaseInitializer.initializeDatabase(candidateConfig);
            candidateConfig.saveToDisk();
            DatabaseConnection.setConfig(candidateConfig);
            savedAndConnected = true;
            dispose();
        } catch (Exception exception) {
            setStatus("Could not connect or save settings: " + exception.getMessage(), ThemePalette.DANGER);
        }
    }

    private void setStatus(String message, Color color) {
        statusLabel.setForeground(color);
        statusLabel.setText("<html>" + escapeHtml(message) + "</html>");
    }

    private String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    public boolean isSavedAndConnected() {
        return savedAndConnected;
    }
}
