package com.unibudget.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Provides JDBC connections to the MariaDB database.
 */
public final class DatabaseConnection {

    private static DatabaseConfig cachedConfig;

    private DatabaseConnection() {
    }

    public static synchronized DatabaseConfig getConfig() {
        if (cachedConfig == null) {
            cachedConfig = DatabaseConfig.load();
        }
        return cachedConfig;
    }

    public static synchronized void setConfig(DatabaseConfig newConfig) {
        if (newConfig == null) {
            throw new IllegalArgumentException("DatabaseConfig must not be null.");
        }
        cachedConfig = newConfig;
    }

    public static synchronized void reloadConfig() {
        cachedConfig = DatabaseConfig.load();
    }

    public static Connection getConnection() throws SQLException {
        DatabaseConfig config = getConfig();
        return DriverManager.getConnection(
                config.getJdbcUrl(),
                config.getUsername(),
                config.getPassword());
    }

    public static boolean testConnection() {
        try (Connection connection = getConnection()) {
            return connection != null && connection.isValid(3);
        } catch (SQLException exception) {
            return false;
        }
    }
}
