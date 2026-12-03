package com.unibudget.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Automatically creates the UniBudget database, all 4 required tables,
 * and default expense/income categories on application startup if missing.
 */
public final class DatabaseInitializer {

    private static final String CREATE_USERS_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS users ("
                    + "user_id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "username VARCHAR(50) NOT NULL UNIQUE, "
                    + "password_hash VARCHAR(64) NOT NULL, "
                    + "full_name VARCHAR(100) NOT NULL, "
                    + "student_id VARCHAR(20) NOT NULL, "
                    + "monthly_allowance DECIMAL(10, 2) NOT NULL DEFAULT 1000.00, "
                    + "is_deleted TINYINT(1) NOT NULL DEFAULT 0, "
                    + "deleted_at TIMESTAMP NULL DEFAULT NULL, "
                    + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP"
                    + ") ENGINE=InnoDB";

    private static final String CREATE_CATEGORIES_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS categories ("
                    + "category_id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "category_name VARCHAR(60) NOT NULL UNIQUE, "
                    + "category_type ENUM('EXPENSE', 'INCOME') NOT NULL DEFAULT 'EXPENSE', "
                    + "description VARCHAR(200) DEFAULT NULL, "
                    + "is_deleted TINYINT(1) NOT NULL DEFAULT 0, "
                    + "deleted_at TIMESTAMP NULL DEFAULT NULL"
                    + ") ENGINE=InnoDB";

    private static final String CREATE_TRANSACTIONS_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS transactions ("
                    + "transaction_id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "user_id INT NOT NULL, "
                    + "category_id INT NOT NULL, "
                    + "title VARCHAR(120) NOT NULL, "
                    + "amount DECIMAL(10, 2) NOT NULL, "
                    + "transaction_date DATE NOT NULL, "
                    + "payment_method VARCHAR(30) NOT NULL DEFAULT 'Cash', "
                    + "notes VARCHAR(255) DEFAULT NULL, "
                    + "is_deleted TINYINT(1) NOT NULL DEFAULT 0, "
                    + "deleted_at TIMESTAMP NULL DEFAULT NULL, "
                    + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "CONSTRAINT fk_transactions_user FOREIGN KEY (user_id) REFERENCES users (user_id) "
                    + "ON UPDATE CASCADE ON DELETE RESTRICT, "
                    + "CONSTRAINT fk_transactions_category FOREIGN KEY (category_id) REFERENCES categories (category_id) "
                    + "ON UPDATE CASCADE ON DELETE RESTRICT, "
                    + "INDEX idx_transactions_user_date (user_id, transaction_date, is_deleted), "
                    + "INDEX idx_transactions_category (category_id)"
                    + ") ENGINE=InnoDB";

    private static final String CREATE_BUDGETS_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS budgets ("
                    + "budget_id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "user_id INT NOT NULL, "
                    + "category_id INT NOT NULL, "
                    + "month_year CHAR(7) NOT NULL, "
                    + "monthly_limit DECIMAL(10, 2) NOT NULL, "
                    + "is_deleted TINYINT(1) NOT NULL DEFAULT 0, "
                    + "deleted_at TIMESTAMP NULL DEFAULT NULL, "
                    + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                    + "CONSTRAINT fk_budgets_user FOREIGN KEY (user_id) REFERENCES users (user_id) "
                    + "ON UPDATE CASCADE ON DELETE RESTRICT, "
                    + "CONSTRAINT fk_budgets_category FOREIGN KEY (category_id) REFERENCES categories (category_id) "
                    + "ON UPDATE CASCADE ON DELETE RESTRICT, "
                    + "UNIQUE KEY uq_budget_user_category_month (user_id, category_id, month_year)"
                    + ") ENGINE=InnoDB";

    private static final String SEED_DEFAULT_CATEGORIES_SQL =
            "INSERT IGNORE INTO categories (category_name, category_type, description) VALUES "
                    + "('Food & Dining', 'EXPENSE', 'Meals, cafe drinks, and groceries'), "
                    + "('Transport', 'EXPENSE', 'Fuel, e-hailing, bus, and parking'), "
                    + "('Hostel & Utilities', 'EXPENSE', 'Rent, electricity, water, and internet'), "
                    + "('Study Materials', 'EXPENSE', 'Textbooks, printing, stationery, and lab gear'), "
                    + "('Entertainment', 'EXPENSE', 'Movies, gaming, outings, and hobbies'), "
                    + "('Personal Care', 'EXPENSE', 'Toiletries, laundry, and health'), "
                    + "('Subscriptions', 'EXPENSE', 'Cloud storage, streaming, and software'), "
                    + "('Part-Time Income', 'INCOME', 'Tutoring, freelance, or campus jobs'), "
                    + "('Scholarship / Aid', 'INCOME', 'PTPTN, JPA, or family bonus allowance')";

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
            schemaStatement.executeUpdate(CREATE_USERS_TABLE_SQL);
            schemaStatement.executeUpdate(CREATE_CATEGORIES_TABLE_SQL);
            schemaStatement.executeUpdate(CREATE_TRANSACTIONS_TABLE_SQL);
            schemaStatement.executeUpdate(CREATE_BUDGETS_TABLE_SQL);
            schemaStatement.executeUpdate(SEED_DEFAULT_CATEGORIES_SQL);
        }
    }
}
