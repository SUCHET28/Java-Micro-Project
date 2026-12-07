package com.example.expensetracker;

import com.example.expensetracker.utils.ExpenseCalculator;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Unit tests verifying financial calculation helpers and zero/edge-case guards.
 */
public class ExpenseCalculatorTest {

    @Test
    public void testRemainingBudget_withinLimit() {
        double remaining = ExpenseCalculator.calculateRemainingBudget(10000.0, 3500.0);
        assertEquals(6500.0, remaining, 0.001);
    }

    @Test
    public void testRemainingBudget_exceeded() {
        double remaining = ExpenseCalculator.calculateRemainingBudget(5000.0, 6250.0);
        assertEquals(-1250.0, remaining, 0.001);
    }

    @Test
    public void testBudgetUtilization_normal() {
        double pct = ExpenseCalculator.calculateBudgetUtilization(10000.0, 7500.0);
        assertEquals(75.0, pct, 0.001);
    }

    @Test
    public void testBudgetUtilization_zeroBudgetSafe() {
        double pct = ExpenseCalculator.calculateBudgetUtilization(0.0, 500.0);
        assertEquals(0.0, pct, 0.001);
    }

    @Test
    public void testCategoryPercentage_normal() {
        double pct = ExpenseCalculator.calculateCategoryPercentage(1250.0, 5000.0);
        assertEquals(25.0, pct, 0.001);
    }

    @Test
    public void testCategoryPercentage_zeroTotalSafe() {
        double pct = ExpenseCalculator.calculateCategoryPercentage(0.0, 0.0);
        assertEquals(0.0, pct, 0.001);
    }

    @Test
    public void testBudgetStatusMessages() {
        assertEquals("Spending is under control.", ExpenseCalculator.getBudgetStatusMessage(40.0));
        assertEquals("Moderate spending.", ExpenseCalculator.getBudgetStatusMessage(50.0));
        assertEquals("Approaching budget limit.", ExpenseCalculator.getBudgetStatusMessage(85.0));
        assertEquals("Budget exceeded.", ExpenseCalculator.getBudgetStatusMessage(105.0));
    }
}
