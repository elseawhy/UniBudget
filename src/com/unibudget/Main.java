package com.unibudget;

import com.formdev.flatlaf.FlatLightLaf;
import com.unibudget.controller.AuthController;
import com.unibudget.util.DatabaseConfig;
import com.unibudget.util.DatabaseConnection;
import com.unibudget.util.DatabaseInitializer;
import com.unibudget.view.DatabaseSetupDialog;
import com.unibudget.view.LoginFrame;
import com.unibudget.view.MainDashboardFrame;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point for UniBudget: Smart Student Expense & Allowance Forecaster.
 */
public class Main {

    public static void main(String[] args) {
        configureLookAndFeel();

        SwingUtilities.invokeLater(() -> {
            if (!ensureDatabaseReady()) {
                return;
            }
            showLoginWindow();
        });
    }

    private static boolean ensureDatabaseReady() {
        if (!DatabaseConfig.hasSavedConfigFile()) {
            DatabaseSetupDialog setupDialog = new DatabaseSetupDialog(
                    null,
                    "Welcome to UniBudget! Enter your MariaDB credentials to initialize and save settings.");
            setupDialog.setVisible(true);
            return setupDialog.isSavedAndConnected();
        }

        try {
            DatabaseInitializer.initializeDatabase();
            if (DatabaseConnection.testConnection()) {
                return true;
            }
        } catch (SQLException exception) {
            DatabaseSetupDialog setupDialog = new DatabaseSetupDialog(
                    null,
                    "Connection failed with saved settings (" + exception.getMessage()
                            + "). Please update your MariaDB credentials.");
            setupDialog.setVisible(true);
            return setupDialog.isSavedAndConnected();
        }

        JOptionPane.showMessageDialog(
                null,
                "Unable to connect to the MariaDB database.",
                "Database Connection Error",
                JOptionPane.ERROR_MESSAGE);
        return false;
    }

    private static void configureLookAndFeel() {
        try {
            FlatLightLaf.setup();
        } catch (Exception exception) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fall back to default Swing look and feel.
            }
        }
    }

    private static void showLoginWindow() {
        AuthController authController = new AuthController();
        LoginFrame loginFrame = new LoginFrame(authController, authenticatedUser -> {
            MainDashboardFrame dashboardFrame = new MainDashboardFrame(
                    authenticatedUser,
                    authController,
                    Main::showLoginWindow);
            dashboardFrame.setVisible(true);
        });
        loginFrame.setVisible(true);
    }
}
