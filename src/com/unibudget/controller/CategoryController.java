package com.unibudget.controller;

import com.unibudget.dao.CategoryDAO;
import com.unibudget.model.Category;
import com.unibudget.util.ValidationException;
import java.sql.SQLException;
import java.util.List;

/**
 * Coordinates validation and persistence for custom expense and income categories.
 */
public class CategoryController {

    private final CategoryDAO categoryDAO;

    public CategoryController() {
        this.categoryDAO = new CategoryDAO();
    }

    public List<Category> getActiveCategories() throws SQLException {
        return categoryDAO.findAllActive();
    }

    public List<Category> getDeletedCategories() throws SQLException {
        return categoryDAO.findDeleted();
    }

    public Category addCategory(String categoryName, String categoryType, String description)
            throws ValidationException, SQLException {
        String cleanName = categoryName == null ? "" : categoryName.trim();
        String cleanType = categoryType == null ? "" : categoryType.trim().toUpperCase();
        String cleanDescription = description == null ? "" : description.trim();

        if (cleanName.length() < 2) {
            throw new ValidationException("Category name must be at least 2 characters.");
        }
        if (!Category.TYPE_EXPENSE.equals(cleanType) && !Category.TYPE_INCOME.equals(cleanType)) {
            throw new ValidationException("Category type must be EXPENSE or INCOME.");
        }
        if (categoryDAO.existsByName(cleanName)) {
            throw new ValidationException("A category with that name already exists.");
        }

        Category category = new Category();
        category.setCategoryName(cleanName);
        category.setCategoryType(cleanType);
        category.setDescription(cleanDescription);
        return categoryDAO.create(category);
    }

    public boolean softDeleteCategory(int categoryId) throws SQLException {
        return categoryDAO.softDelete(categoryId);
    }

    public boolean restoreCategory(int categoryId) throws SQLException {
        return categoryDAO.restore(categoryId);
    }
}
