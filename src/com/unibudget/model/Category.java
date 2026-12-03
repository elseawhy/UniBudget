package com.unibudget.model;

/**
 * Represents a spending or income category.
 */
public class Category extends BaseEntity {

    public static final String TYPE_EXPENSE = "EXPENSE";
    public static final String TYPE_INCOME = "INCOME";

    private int categoryId;
    private String categoryName;
    private String categoryType;
    private String description;

    public Category() {
    }

    public Category(int categoryId, String categoryName, String categoryType, String description) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.categoryType = categoryType;
        this.description = description;
    }

    @Override
    public int getEntityId() {
        return categoryId;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getCategoryType() {
        return categoryType;
    }

    public void setCategoryType(String categoryType) {
        this.categoryType = categoryType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        if (categoryType == null || categoryType.isEmpty()) {
            return categoryName;
        }
        return categoryName + " (" + categoryType + ")";
    }
}
