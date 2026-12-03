package com.unibudget;

import com.formdev.flatlaf.FlatLightLaf;
import com.unibudget.controller.AuthController;
import com.unibudget.util.DatabaseConnection;
import com.unibudget.view.LoginFrame;
import com.unibudget.view.MainDashboardFrame;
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
            if (!DatabaseConnection.testConnection()) {
                JOptionPane.showMessageDialog(
                        null,
                        "Unable to connect to the MariaDB database.\n"
                                + "Please ensure MariaDB is running, sql/schema.sql has been imported,\n"
                                + "and config/database.properties has valid credentials.",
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
