package com.unibudget.util;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Loads MariaDB/MySQL connection settings from config/database.properties,
 * with fallback to environment variables and sensible defaults.
 */
public final class DatabaseConfig {

    private static final String DEFAULT_CONFIG_PATH = "config/database.properties";
    private static final String DEFAULT_HOST = "localhost";
    private static final String DEFAULT_PORT = "3306";
    private static final String DEFAULT_DATABASE = "unibudget_db";
    private static final String DEFAULT_USERNAME = "root";
    private static final String DEFAULT_PASSWORD = "";

    private final String host;
    private final String port;
    private final String databaseName;
    private final String username;
    private final String password;

    private DatabaseConfig(String host, String port, String databaseName, String username, String password) {
        this.host = host;
        this.port = port;
        this.databaseName = databaseName;
        this.username = username;
        this.password = password;
    }

    public static DatabaseConfig of(
            String host,
            String port,
            String databaseName,
            String username,
            String password) {
        String cleanHost = (host == null || host.isBlank()) ? DEFAULT_HOST : host.trim();
        String cleanPort = (port == null || port.isBlank()) ? DEFAULT_PORT : port.trim();
        String cleanDatabase = (databaseName == null || databaseName.isBlank()) ? DEFAULT_DATABASE : databaseName.trim();
        String cleanUsername = (username == null || username.isBlank()) ? DEFAULT_USERNAME : username.trim();
        String cleanPassword = password == null ? "" : password;
        return new DatabaseConfig(cleanHost, cleanPort, cleanDatabase, cleanUsername, cleanPassword);
    }

    public static boolean hasSavedConfigFile() {
        return Files.exists(Paths.get(DEFAULT_CONFIG_PATH));
    }

    public static Path getConfigFilePath() {
        return Paths.get(DEFAULT_CONFIG_PATH);
    }

    public void saveToDisk() throws IOException {
        saveToDisk(Paths.get(DEFAULT_CONFIG_PATH));
    }

    public void saveToDisk(Path targetPath) throws IOException {
        Path parentDirectory = targetPath.getParent();
        if (parentDirectory != null && !Files.exists(parentDirectory)) {
            Files.createDirectories(parentDirectory);
        }

        Properties properties = new Properties();
        properties.setProperty("db.host", host);
        properties.setProperty("db.port", port);
        properties.setProperty("db.name", databaseName);
        properties.setProperty("db.username", username);
        properties.setProperty("db.password", password);

        try (OutputStream outputStream = new FileOutputStream(targetPath.toFile())) {
            properties.store(outputStream, "UniBudget Local MariaDB Configuration");
        }
    }

    public static DatabaseConfig load() {
        Properties properties = new Properties();
        Path configPath = Paths.get(DEFAULT_CONFIG_PATH);

        if (Files.exists(configPath)) {
            try (InputStream inputStream = new FileInputStream(configPath.toFile())) {
                properties.load(inputStream);
            } catch (IOException exception) {
                System.err.println("Warning: Could not read " + DEFAULT_CONFIG_PATH + ": " + exception.getMessage());
            }
        }

        String host = resolveValue(properties, "db.host", "UNIBUDGET_DB_HOST", DEFAULT_HOST);
        String port = resolveValue(properties, "db.port", "UNIBUDGET_DB_PORT", DEFAULT_PORT);
        String databaseName = resolveValue(properties, "db.name", "UNIBUDGET_DB_NAME", DEFAULT_DATABASE);
        String username = resolveValue(properties, "db.username", "UNIBUDGET_DB_USER", DEFAULT_USERNAME);
        String password = resolveValue(properties, "db.password", "UNIBUDGET_DB_PASS", DEFAULT_PASSWORD);

        return new DatabaseConfig(host, port, databaseName, username, password);
    }

    private static String resolveValue(
            Properties properties,
            String propertyKey,
            String environmentKey,
            String defaultValue) {
        String environmentValue = System.getenv(environmentKey);
        if (environmentValue != null && !environmentValue.isEmpty()) {
            return environmentValue;
        }
        String propertyValue = properties.getProperty(propertyKey);
        if (propertyValue != null) {
            return propertyValue.trim();
        }
        return defaultValue;
    }

    public String getServerJdbcUrl() {
        return "jdbc:mariadb://" + host + ":" + port
                + "/?useUnicode=true&characterEncoding=utf8mb4";
    }

    public String getJdbcUrl() {
        return "jdbc:mariadb://" + host + ":" + port + "/" + databaseName
                + "?useUnicode=true&characterEncoding=utf8mb4";
    }

    public String getHost() {
        return host;
    }

    public String getPort() {
        return port;
    }

    public String getDatabaseName() {
        return databaseName;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }
}
