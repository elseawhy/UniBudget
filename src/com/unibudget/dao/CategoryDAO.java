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
 * Data Access Object for transaction and budget categories.
 */
public class CategoryDAO {

    public List<Category> findAllActive() throws SQLException {
        String query = "SELECT category_id, category_name, category_type, description, is_deleted, deleted_at "
                + "FROM categories WHERE is_deleted = 0 ORDER BY category_type ASC, category_name ASC";
        return executeListQuery(query, null);
    }

    public List<Category> findActiveByType(String categoryType) throws SQLException {
        String query = "SELECT category_id, category_name, category_type, description, is_deleted, deleted_at "
                + "FROM categories WHERE is_deleted = 0 AND category_type = ? ORDER BY category_name ASC";
        return executeListQuery(query, categoryType);
    }

    public Category create(Category category) throws SQLException {
        String query = "INSERT INTO categories (category_name, category_type, description) VALUES (?, ?, ?)";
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
        String query = "UPDATE categories SET is_deleted = 1, deleted_at = NOW() WHERE category_id = ?";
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
        category.setCategoryId(resultSet.getInt("category_id"));
        category.setCategoryName(resultSet.getString("category_name"));
        category.setCategoryType(resultSet.getString("category_type"));
        category.setDescription(resultSet.getString("description"));
        category.setDeleted(resultSet.getInt("is_deleted") == 1);

        Timestamp deletedTimestamp = resultSet.getTimestamp("deleted_at");
        if (deletedTimestamp != null) {
            category.setDeletedAt(deletedTimestamp.toLocalDateTime());
        }
        return category;
    }
}
