package com.example.expensetracker.models;

/**
 * Model class representing a monthly budget limit.
 */
public class Budget {
    private int budgetId;
    private double monthlyLimit;
    private int month;
    private int year;

    public Budget() {
    }

    public Budget(double monthlyLimit, int month, int year) {
        this.monthlyLimit = monthlyLimit;
        this.month = month;
        this.year = year;
    }

    public Budget(int budgetId, double monthlyLimit, int month, int year) {
        this.budgetId = budgetId;
        this.monthlyLimit = monthlyLimit;
        this.month = month;
        this.year = year;
    }

    public int getBudgetId() {
        return budgetId;
    }

    public void setBudgetId(int budgetId) {
        this.budgetId = budgetId;
    }

    public double getMonthlyLimit() {
        return monthlyLimit;
    }

    public void setMonthlyLimit(double monthlyLimit) {
        this.monthlyLimit = monthlyLimit;
    }

    public int getMonth() {
        return month;
    }

    public void setMonth(int month) {
        this.month = month;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }
}
