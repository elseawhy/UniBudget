package com.unibudget.dao;

import com.unibudget.model.Category;
import com.unibudget.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for transaction and budget categories in the CATEGORY table.
 */
public class CategoryDAO {

    public List<Category> findAllActive() throws SQLException {
        String query = "SELECT CategoryID, CategoryName, CategoryType, Description, CreationTime, DeletionTime "
                + "FROM `CATEGORY` WHERE DeletionTime IS NULL ORDER BY CategoryType ASC, CategoryName ASC";
        return executeListQuery(query, null);
    }

    public List<Category> findActiveByType(String categoryType) throws SQLException {
        String query = "SELECT CategoryID, CategoryName, CategoryType, Description, CreationTime, DeletionTime "
                + "FROM `CATEGORY` WHERE DeletionTime IS NULL AND CategoryType = ? ORDER BY CategoryName ASC";
        return executeListQuery(query, categoryType);
    }

    public List<Category> findDeleted() throws SQLException {
        String query = "SELECT CategoryID, CategoryName, CategoryType, Description, CreationTime, DeletionTime "
                + "FROM `CATEGORY` WHERE DeletionTime IS NOT NULL ORDER BY DeletionTime DESC, CategoryName ASC";
        return executeListQuery(query, null);
    }

    public boolean existsByName(String categoryName) throws SQLException {
        String query = "SELECT 1 FROM `CATEGORY` WHERE LOWER(CategoryName) = LOWER(?)";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, categoryName);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public Category create(Category category) throws SQLException {
        String query = "INSERT INTO `CATEGORY` (CategoryName, CategoryType, Description) VALUES (?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, category.getCategoryName());
            statement.setString(2, category.getCategoryType());
            statement.setString(3, category.getDescription());
            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    category.setCategoryId(generatedKeys.getInt(1));
                }
            }
        }
        return category;
    }

    public boolean softDelete(int categoryId) throws SQLException {
        String query = "UPDATE `CATEGORY` SET DeletionTime = NOW() WHERE CategoryID = ? AND DeletionTime IS NULL";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, categoryId);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean restore(int categoryId) throws SQLException {
        String query = "UPDATE `CATEGORY` SET DeletionTime = NULL WHERE CategoryID = ? AND DeletionTime IS NOT NULL";
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, categoryId);
            return statement.executeUpdate() > 0;
        }
    }

    private List<Category> executeListQuery(String query, String categoryType) throws SQLException {
        List<Category> categories = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(query)) {
            if (categoryType != null) {
                statement.setString(1, categoryType);
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    categories.add(mapRow(resultSet));
                }
            }
        }
        return categories;
    }

    private Category mapRow(ResultSet resultSet) throws SQLException {
        Category category = new Category();
        category.setCategoryId(resultSet.getInt("CategoryID"));
        category.setCategoryName(resultSet.getString("CategoryName"));
        category.setCategoryType(resultSet.getString("CategoryType"));
        category.setDescription(resultSet.getString("Description"));

        Timestamp creationTimestamp = resultSet.getTimestamp("CreationTime");
        if (creationTimestamp != null) {
            category.setCreationTime(creationTimestamp.toLocalDateTime());
        }

        Timestamp deletionTimestamp = resultSet.getTimestamp("DeletionTime");
        if (deletionTimestamp != null) {
            category.setDeletionTime(deletionTimestamp.toLocalDateTime());
        }
        return category;
    }
}
