package com.unibudget.controller;

import com.unibudget.dao.CategoryDAO;
import com.unibudget.dao.TransactionDAO;
import com.unibudget.model.Category;
import com.unibudget.model.Transaction;
import com.unibudget.util.ValidationException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Coordinates validation and persistence for student transactions and categories.
 */
public class TransactionController {

    private final TransactionDAO transactionDAO;
    private final CategoryDAO categoryDAO;

    public TransactionController() {
        this.transactionDAO = new TransactionDAO();
        this.categoryDAO = new CategoryDAO();
    }

    public List<Category> getAllActiveCategories() throws SQLException {
        return categoryDAO.findAllActive();
    }

    public List<Transaction> searchActiveTransactions(
            int userId,
            String monthYear,
            String keyword,
            Integer categoryId,
            String categoryType) throws SQLException {
        return transactionDAO.searchActive(userId, monthYear, keyword, categoryId, categoryType, null);
    }

    public List<Transaction> searchActiveTransactions(
            int userId,
            String monthYear,
            String keyword,
            Integer categoryId,
            String categoryType,
            String paymentMethod) throws SQLException {
        return transactionDAO.searchActive(userId, monthYear, keyword, categoryId, categoryType, paymentMethod);
    }

    public Transaction addTransaction(Transaction transaction) throws ValidationException, SQLException {
        validateTransaction(transaction);
        return transactionDAO.create(transaction);
    }

    public boolean updateTransaction(Transaction transaction) throws ValidationException, SQLException {
        if (transaction == null || transaction.getTransactionId() <= 0) {
            throw new ValidationException("A valid transaction ID is required for update.");
        }
        validateTransaction(transaction);
        return transactionDAO.update(transaction);
    }

    public boolean softDeleteTransaction(int transactionId, int userId) throws SQLException {
        return transactionDAO.softDelete(transactionId, userId);
    }

    public boolean restoreTransaction(int transactionId, int userId) throws SQLException {
        return transactionDAO.restore(transactionId, userId);
    }

    public List<Transaction> getDeletedTransactions(int userId) throws SQLException {
        return transactionDAO.findDeletedByUser(userId);
    }

    public Map<String, Double> getExpenseTotalsByCategory(int userId, String monthYear) throws SQLException {
        return transactionDAO.getExpenseTotalsByCategory(userId, monthYear);
    }

    public Map<String, Double> getDailyExpenseTotalsForMonth(int userId, String monthYear) throws SQLException {
        return transactionDAO.getDailyExpenseTotalsForMonth(userId, monthYear);
    }

    private void validateTransaction(Transaction transaction) throws ValidationException {
        if (transaction == null) {
            throw new ValidationException("Transaction details are required.");
        }
        if (transaction.getTitle() == null || transaction.getTitle().isBlank()) {
            throw new ValidationException("Transaction title is required.");
        }
        if (transaction.getCategoryId() <= 0) {
            throw new ValidationException("Please select a valid category.");
        }
        if (transaction.getAmount() <= 0.0) {
            throw new ValidationException("Amount must be greater than RM 0.00.");
        }
        if (transaction.getTransactionDate() == null) {
            throw new ValidationException("Transaction date is required.");
        }
        if (transaction.getPaymentMethod() == null || transaction.getPaymentMethod().isBlank()) {
            transaction.setPaymentMethod("Cash");
        }
        transaction.setTitle(transaction.getTitle().trim());
        if (transaction.getNotes() != null) {
            transaction.setNotes(transaction.getNotes().trim());
        }
    }
}
