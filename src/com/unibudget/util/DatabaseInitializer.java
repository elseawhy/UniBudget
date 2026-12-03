package com.unibudget.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Automatically creates the UniBudget database, all 4 required tables
 * (USER, CATEGORY, TRANSACTION, BUDGET), and default categories on startup if missing.
 */
public final class DatabaseInitializer {

    private static final String CREATE_USER_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS `USER` ("
                    + "UserID INT AUTO_INCREMENT PRIMARY KEY, "
                    + "Username VARCHAR(50) NOT NULL UNIQUE, "
                    + "PasswordHash VARCHAR(64) NOT NULL, "
                    + "MonthlyAllowance DECIMAL(10, 2) NOT NULL DEFAULT 1000.00, "
                    + "CreationTime TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "DeletionTime TIMESTAMP NULL DEFAULT NULL"
                    + ") ENGINE=InnoDB";

    private static final String CREATE_CATEGORY_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS `CATEGORY` ("
                    + "CategoryID INT AUTO_INCREMENT PRIMARY KEY, "
                    + "CategoryName VARCHAR(60) NOT NULL UNIQUE, "
                    + "CategoryType ENUM('EXPENSE', 'INCOME') NOT NULL DEFAULT 'EXPENSE', "
                    + "Description VARCHAR(200) DEFAULT NULL, "
                    + "CreationTime TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "DeletionTime TIMESTAMP NULL DEFAULT NULL"
                    + ") ENGINE=InnoDB";

    private static final String CREATE_TRANSACTION_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS `TRANSACTION` ("
                    + "TransactionID INT AUTO_INCREMENT PRIMARY KEY, "
                    + "UserID INT NOT NULL, "
                    + "CategoryID INT NOT NULL, "
                    + "Title VARCHAR(120) NOT NULL, "
                    + "Amount DECIMAL(10, 2) NOT NULL, "
                    + "TransactionDate DATE NOT NULL, "
                    + "PaymentMethod VARCHAR(30) NOT NULL DEFAULT 'Cash', "
                    + "Notes VARCHAR(255) DEFAULT NULL, "
                    + "CreationTime TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "DeletionTime TIMESTAMP NULL DEFAULT NULL, "
                    + "CONSTRAINT FkTransactionUser FOREIGN KEY (UserID) REFERENCES `USER` (UserID) "
                    + "ON UPDATE CASCADE ON DELETE RESTRICT, "
                    + "CONSTRAINT FkTransactionCategory FOREIGN KEY (CategoryID) REFERENCES `CATEGORY` (CategoryID) "
                    + "ON UPDATE CASCADE ON DELETE RESTRICT, "
                    + "INDEX IdxTransactionUserDate (UserID, TransactionDate, DeletionTime), "
                    + "INDEX IdxTransactionCategory (CategoryID)"
                    + ") ENGINE=InnoDB";

    private static final String CREATE_BUDGET_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS `BUDGET` ("
                    + "BudgetID INT AUTO_INCREMENT PRIMARY KEY, "
                    + "UserID INT NOT NULL, "
                    + "CategoryID INT NOT NULL, "
                    + "MonthYear CHAR(7) NOT NULL, "
                    + "MonthlyLimit DECIMAL(10, 2) NOT NULL, "
                    + "CreationTime TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "DeletionTime TIMESTAMP NULL DEFAULT NULL, "
                    + "CONSTRAINT FkBudgetUser FOREIGN KEY (UserID) REFERENCES `USER` (UserID) "
                    + "ON UPDATE CASCADE ON DELETE RESTRICT, "
                    + "CONSTRAINT FkBudgetCategory FOREIGN KEY (CategoryID) REFERENCES `CATEGORY` (CategoryID) "
                    + "ON UPDATE CASCADE ON DELETE RESTRICT, "
                    + "UNIQUE KEY UqBudgetUserCategoryMonth (UserID, CategoryID, MonthYear)"
                    + ") ENGINE=InnoDB";

    private static final String SEED_DEFAULT_CATEGORIES_SQL =
            "INSERT IGNORE INTO `CATEGORY` (CategoryName, CategoryType, Description) VALUES "
                    + "('Food & Dining', 'EXPENSE', 'Meals, cafe drinks, and groceries'), "
                    + "('Transport', 'EXPENSE', 'Fuel, e-hailing, bus, and parking'), "
                    + "('Hostel & Utilities', 'EXPENSE', 'Rent, electricity, water, and internet'), "
                    + "('Study Materials', 'EXPENSE', 'Textbooks, printing, stationery, and lab gear'), "
                    + "('Entertainment', 'EXPENSE', 'Movies, gaming, outings, and hobbies'), "
                    + "('Personal Care', 'EXPENSE', 'Toiletries, laundry, and health'), "
                    + "('Subscriptions', 'EXPENSE', 'Cloud storage, streaming, and software'), "
                    + "('Part-Time Income', 'INCOME', 'Tutoring, freelance, or campus jobs'), "
                    + "('Scholarship / Aid', 'INCOME', 'PTPTN, JPA, or family bonus allowance')";

    private static final String SEED_SAMPLE_BUDGETS_SQL =
            "INSERT IGNORE INTO `BUDGET` (UserID, CategoryID, MonthYear, MonthlyLimit) VALUES "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Food & Dining'), DATE_FORMAT(CURDATE(), '%Y-%m'), 450.00), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Transport'), DATE_FORMAT(CURDATE(), '%Y-%m'), 150.00), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Hostel & Utilities'), DATE_FORMAT(CURDATE(), '%Y-%m'), 300.00), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Study Materials'), DATE_FORMAT(CURDATE(), '%Y-%m'), 120.00), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Entertainment'), DATE_FORMAT(CURDATE(), '%Y-%m'), 60.00), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Subscriptions'), DATE_FORMAT(CURDATE(), '%Y-%m'), 40.00)";

    private static final String SEED_SAMPLE_TRANSACTIONS_SQL =
            "INSERT INTO `TRANSACTION` (UserID, CategoryID, Title, Amount, TransactionDate, PaymentMethod, Notes, DeletionTime) VALUES "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Hostel & Utilities'), 'Monthly Wi-Fi & Electricity Share', 55.00, STR_TO_DATE(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '%Y-%m-%d'), 'DuitNow QR', 'Split equally with housemates', NULL), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Food & Dining'), 'Cafeteria Nasi Ayam & Teh Ais', 12.50, STR_TO_DATE(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '%Y-%m-%d'), 'DuitNow QR', 'Lunch between lectures', NULL), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Study Materials'), 'BITP3113 Lab Manual Printing', 18.00, LEAST(DATE_ADD(STR_TO_DATE(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '%Y-%m-%d'), INTERVAL 1 DAY), CURDATE()), 'Cash', 'Campus print shop', NULL), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Food & Dining'), 'Weekly Mini-Mart Groceries', 34.80, LEAST(DATE_ADD(STR_TO_DATE(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '%Y-%m-%d'), INTERVAL 1 DAY), CURDATE()), 'Debit Card', 'Bread, eggs, milk, and oats', NULL), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Entertainment'), 'Cinema Ticket & Snacks', 52.00, LEAST(DATE_ADD(STR_TO_DATE(DATE_FORMAT(CURDATE(), '%Y-%m-01'), '%Y-%m-%d'), INTERVAL 1 DAY), CURDATE()), 'E-Wallet', 'Weekend movie outing', NULL), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Transport'), 'Motorcycle Fuel Refill', 14.00, CURDATE(), 'Cash', 'RON95 full tank', NULL), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Subscriptions'), 'Student Cloud Storage Plan', 12.90, CURDATE(), 'Debit Card', 'Monthly backup plan', NULL), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Part-Time Income'), 'Java Lab Peer Tutoring', 150.00, CURDATE(), 'Bank Transfer', 'Assisted junior lab session', NULL), "
                    + "(?, (SELECT CategoryID FROM `CATEGORY` WHERE CategoryName = 'Food & Dining'), 'Duplicate Coffee Entry', 9.50, CURDATE(), 'E-Wallet', 'Accidentally entered twice', NOW())";

    private DatabaseInitializer() {
    }

    public static void testServerConnection(DatabaseConfig config) throws SQLException {
        try (Connection serverConnection = DriverManager.getConnection(
                config.getServerJdbcUrl(),
                config.getUsername(),
                config.getPassword())) {
            if (serverConnection == null || !serverConnection.isValid(3)) {
                throw new SQLException("MariaDB server connection validation failed.");
            }
        }
    }

    public static void initializeDatabase() throws SQLException {
        initializeDatabase(DatabaseConnection.getConfig());
    }

    public static void initializeDatabase(DatabaseConfig config) throws SQLException {
        String databaseName = config.getDatabaseName();
        if (databaseName == null || !databaseName.matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException("Invalid database name: " + databaseName);
        }

        try (Connection serverConnection = DriverManager.getConnection(
                config.getServerJdbcUrl(),
                config.getUsername(),
                config.getPassword());
                Statement serverStatement = serverConnection.createStatement()) {
            serverStatement.executeUpdate(
                    "CREATE DATABASE IF NOT EXISTS `" + databaseName
                            + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }

        try (Connection databaseConnection = DriverManager.getConnection(
                config.getJdbcUrl(),
                config.getUsername(),
                config.getPassword());
                Statement schemaStatement = databaseConnection.createStatement()) {
            schemaStatement.executeUpdate(CREATE_USER_TABLE_SQL);
            schemaStatement.executeUpdate(CREATE_CATEGORY_TABLE_SQL);
            schemaStatement.executeUpdate(CREATE_TRANSACTION_TABLE_SQL);
            schemaStatement.executeUpdate(CREATE_BUDGET_TABLE_SQL);
            schemaStatement.executeUpdate(SEED_DEFAULT_CATEGORIES_SQL);
            seedDemoAccountIfMissing(databaseConnection);
        }
    }

    private static void seedDemoAccountIfMissing(Connection connection) throws SQLException {
        try (PreparedStatement checkStatement = connection.prepareStatement(
                "SELECT UserID FROM `USER` WHERE Username = 'demo'")) {
            try (ResultSet resultSet = checkStatement.executeQuery()) {
                if (resultSet.next()) {
                    return;
                }
            }
        }

        int demoUserId;
        try (PreparedStatement insertUserStatement = connection.prepareStatement(
                "INSERT INTO `USER` (Username, PasswordHash, MonthlyAllowance) VALUES ('demo', ?, 1200.00)",
                Statement.RETURN_GENERATED_KEYS)) {
            insertUserStatement.setString(1, PasswordHasher.hashPassword("demo"));
            insertUserStatement.executeUpdate();
            try (ResultSet generatedKeys = insertUserStatement.getGeneratedKeys()) {
                if (!generatedKeys.next()) {
                    return;
                }
                demoUserId = generatedKeys.getInt(1);
            }
        }

        try (PreparedStatement budgetStatement = connection.prepareStatement(SEED_SAMPLE_BUDGETS_SQL)) {
            for (int index = 1; index <= 6; index++) {
                budgetStatement.setInt(index, demoUserId);
            }
            budgetStatement.executeUpdate();
        }

        try (PreparedStatement transactionStatement = connection.prepareStatement(SEED_SAMPLE_TRANSACTIONS_SQL)) {
            for (int index = 1; index <= 9; index++) {
                transactionStatement.setInt(index, demoUserId);
            }
            transactionStatement.executeUpdate();
        }
    }
}
