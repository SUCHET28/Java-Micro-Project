package com.example.expensetracker.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Shared constants and formatting helpers for Smart Expense Tracker.
 */
public final class Constants {

    private Constants() {
    }

    public static final String EXTRA_EXPENSE_ID = "extra_expense_id";

    public static final String[] CATEGORIES = new String[]{
            "Food",
            "Travel",
            "Shopping",
            "Education",
            "Entertainment",
            "Healthcare",
            "Bills",
            "Others"
    };

    public static final String DATE_FORMAT = "yyyy-MM-dd";

    public static String getTodayDate() {
        SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.US);
        return sdf.format(Calendar.getInstance().getTime());
    }

    public static String formatCurrency(double amount) {
        return String.format(Locale.US, "₹%.2f", amount);
    }
}
