package com.unibudget.util;

import com.unibudget.model.BaseEntity;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * Provides JDBC connections and shared ResultSet mapping helpers for MariaDB.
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

    public static Connection getConnection() throws SQLException {
        DatabaseConfig config = getConfig();
        return DriverManager.getConnection(
                config.getJdbcUrl(),
                config.getUsername(),
                config.getPassword());
    }

    public static void populateTimestamps(BaseEntity entity, ResultSet resultSet) throws SQLException {
        Timestamp creationTimestamp = resultSet.getTimestamp("CreationTime");
        if (creationTimestamp != null) {
            entity.setCreationTime(creationTimestamp.toLocalDateTime());
        }
        Timestamp deletionTimestamp = resultSet.getTimestamp("DeletionTime");
        if (deletionTimestamp != null) {
            entity.setDeletionTime(deletionTimestamp.toLocalDateTime());
        }
    }
}
