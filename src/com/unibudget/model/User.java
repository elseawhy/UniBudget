package com.unibudget.model;

/**
 * Represents a user account in UniBudget.
 */
public class User extends BaseEntity {

    private int userId;
    private String username;
    private String passwordHash;
    private double monthlyAllowance;

    public User() {
    }

    public User(int userId, String username, String passwordHash, double monthlyAllowance) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.monthlyAllowance = monthlyAllowance;
    }

    @Override
    public int getEntityId() {
        return userId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public double getMonthlyAllowance() {
        return monthlyAllowance;
    }

    public void setMonthlyAllowance(double monthlyAllowance) {
        this.monthlyAllowance = monthlyAllowance;
    }
}
