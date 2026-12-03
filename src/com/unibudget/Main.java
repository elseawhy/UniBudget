package com.unibudget;

import com.formdev.flatlaf.FlatLightLaf;
import com.unibudget.controller.AuthController;
import com.unibudget.util.DatabaseConnection;
import com.unibudget.util.DatabaseInitializer;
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
            try {
                DatabaseInitializer.initializeDatabase();
            } catch (SQLException exception) {
                JOptionPane.showMessageDialog(
                        null,
                        "Unable to initialize or connect to the MariaDB database.\n"
                                + "Please ensure MariaDB is running and config/database.properties\n"
                                + "has valid credentials.\n\nDetails: " + exception.getMessage(),
                        "Database Initialization Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (!DatabaseConnection.testConnection()) {
                JOptionPane.showMessageDialog(
                        null,
                        "Unable to connect to the MariaDB database.\n"
                                + "Please check config/database.properties and try again.",
                        "Database Connection Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
            showLoginWindow();
        });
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
