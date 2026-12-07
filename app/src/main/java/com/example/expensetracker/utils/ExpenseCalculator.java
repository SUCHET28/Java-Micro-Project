package com.example.expensetracker.utils;

/**
 * Reusable financial calculation helpers with safe zero/negative guards.
 */
public final class ExpenseCalculator {

    private ExpenseCalculator() {
    }

    /**
     * Calculates remaining budget: monthlyBudget - monthlyExpenses.
     * Negative result indicates the amount by which spending exceeded the budget.
     */
    public static double calculateRemainingBudget(double monthlyBudget, double monthlyExpenses) {
        return monthlyBudget - monthlyExpenses;
    }

    /**
     * Calculates budget utilization percentage: (monthlyExpenses / monthlyBudget) * 100.
     * Returns 0.0 safely when monthlyBudget is zero or negative.
     */
    public static double calculateBudgetUtilization(double monthlyBudget, double monthlyExpenses) {
        if (monthlyBudget <= 0.0) {
            return 0.0;
        }
        return (monthlyExpenses / monthlyBudget) * 100.0;
    }

    /**
     * Calculates a category's share of total spending as a percentage (0-100).
     * Returns 0.0 safely when grandTotal is zero or negative.
     */
    public static double calculateCategoryPercentage(double categoryTotal, double grandTotal) {
        if (grandTotal <= 0.0 || categoryTotal <= 0.0) {
            return 0.0;
        }
        return (categoryTotal / grandTotal) * 100.0;
    }

    /**
     * Returns the human-readable budget status message for a given utilization percentage.
     */
    public static String getBudgetStatusMessage(double utilizationPercent) {
        if (utilizationPercent >= 100.0) {
            return "Budget exceeded.";
        } else if (utilizationPercent >= 80.0) {
            return "Approaching budget limit.";
        } else if (utilizationPercent >= 50.0) {
            return "Moderate spending.";
        } else {
            return "Spending is under control.";
        }
    }
}
