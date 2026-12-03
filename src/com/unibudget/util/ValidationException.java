package com.unibudget.util;

/**
 * Custom checked exception thrown when user input violates UniBudget business rules.
 */
public class ValidationException extends Exception {

    public ValidationException(String message) {
        super(message);
    }
}
