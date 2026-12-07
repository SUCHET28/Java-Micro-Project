package com.example.expensetracker.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.expensetracker.models.Budget;
import com.example.expensetracker.models.Expense;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * SQLiteOpenHelper managing ExpenseTracker.db with 'expenses' and 'budgets' tables.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "DatabaseHelper";

    public static final String DATABASE_NAME = "ExpenseTracker.db";
    public static final int DATABASE_VERSION = 1;

    // Expenses table
    public static final String TABLE_EXPENSES = "expenses";
    public static final String COL_EXPENSE_ID = "expense_id";
    public static final String COL_AMOUNT = "amount";
    public static final String COL_CATEGORY = "category";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_EXPENSE_DATE = "expense_date";

    // Budgets table
    public static final String TABLE_BUDGETS = "budgets";
    public static final String COL_BUDGET_ID = "budget_id";
    public static final String COL_MONTHLY_LIMIT = "monthly_limit";
    public static final String COL_MONTH = "month";
    public static final String COL_YEAR = "year";

    private static final String CREATE_TABLE_EXPENSES =
            "CREATE TABLE " + TABLE_EXPENSES + " ("
                    + COL_EXPENSE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_AMOUNT + " REAL NOT NULL, "
                    + COL_CATEGORY + " TEXT NOT NULL, "
                    + COL_DESCRIPTION + " TEXT, "
                    + COL_EXPENSE_DATE + " TEXT NOT NULL"
                    + ");";

    private static final String CREATE_TABLE_BUDGETS =
            "CREATE TABLE " + TABLE_BUDGETS + " ("
                    + COL_BUDGET_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_MONTHLY_LIMIT + " REAL NOT NULL, "
                    + COL_MONTH + " INTEGER NOT NULL, "
                    + COL_YEAR + " INTEGER NOT NULL, "
                    + "UNIQUE (" + COL_MONTH + ", " + COL_YEAR + ")"
                    + ");";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_EXPENSES);
        db.execSQL(CREATE_TABLE_BUDGETS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EXPENSES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BUDGETS);
        onCreate(db);
    }

    // ==================== EXPENSE OPERATIONS ====================

    /**
     * Inserts a new expense record into the database.
     *
     * @return the row ID of the newly inserted expense, or -1 if an error occurred.
     */
    public long addExpense(Expense expense) {
        if (expense == null) {
            return -1;
        }
        long result = -1;
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(COL_AMOUNT, expense.getAmount());
            values.put(COL_CATEGORY, expense.getCategory());
            values.put(COL_DESCRIPTION, expense.getDescription());
            values.put(COL_EXPENSE_DATE, expense.getExpenseDate());
            result = db.insert(TABLE_EXPENSES, null, values);
        } catch (SQLiteException e) {
            Log.e(TAG, "Error adding expense", e);
        }
        return result;
    }

    /**
     * Retrieves all expenses ordered by date descending, then ID descending.
     */
    public List<Expense> getAllExpenses() {
        List<Expense> expenses = new ArrayList<>();
        String query = "SELECT * FROM " + TABLE_EXPENSES
                + " ORDER BY " + COL_EXPENSE_DATE + " DESC, " + COL_EXPENSE_ID + " DESC";
        Cursor cursor = null;
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            cursor = db.rawQuery(query, null);
            if (cursor.moveToFirst()) {
                do {
                    expenses.add(cursorToExpense(cursor));
                } while (cursor.moveToNext());
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error retrieving all expenses", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return expenses;
    }

    /**
     * Retrieves a single expense by its ID using a parameterized query.
     */
    public Expense getExpenseById(int expenseId) {
        Expense expense = null;
        String query = "SELECT * FROM " + TABLE_EXPENSES
                + " WHERE " + COL_EXPENSE_ID + " = ?";
        Cursor cursor = null;
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            cursor = db.rawQuery(query, new String[]{String.valueOf(expenseId)});
            if (cursor.moveToFirst()) {
                expense = cursorToExpense(cursor);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error retrieving expense by ID: " + expenseId, e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return expense;
    }

    /**
     * Updates an existing expense record using parameterized WHERE clause.
     *
     * @return number of rows affected.
     */
    public int updateExpense(Expense expense) {
        if (expense == null) {
            return 0;
        }
        int rowsAffected = 0;
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(COL_AMOUNT, expense.getAmount());
            values.put(COL_CATEGORY, expense.getCategory());
            values.put(COL_DESCRIPTION, expense.getDescription());
            values.put(COL_EXPENSE_DATE, expense.getExpenseDate());

            rowsAffected = db.update(
                    TABLE_EXPENSES,
                    values,
                    COL_EXPENSE_ID + " = ?",
                    new String[]{String.valueOf(expense.getExpenseId())}
            );
        } catch (SQLiteException e) {
            Log.e(TAG, "Error updating expense ID: " + expense.getExpenseId(), e);
        }
        return rowsAffected;
    }

    /**
     * Deletes an expense record by its ID.
     *
     * @return number of rows deleted.
     */
    public int deleteExpense(int expenseId) {
        int rowsDeleted = 0;
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            rowsDeleted = db.delete(
                    TABLE_EXPENSES,
                    COL_EXPENSE_ID + " = ?",
                    new String[]{String.valueOf(expenseId)}
            );
        } catch (SQLiteException e) {
            Log.e(TAG, "Error deleting expense ID: " + expenseId, e);
        }
        return rowsDeleted;
    }

    // ==================== BUDGET OPERATIONS ====================

    /**
     * Inserts a new monthly budget or updates the existing limit for that month and year.
     *
     * @return row ID on insert, existing budgetId on update, or -1 on error.
     */
    public long addOrUpdateBudget(Budget budget) {
        if (budget == null) {
            return -1;
        }
        long result = -1;
        try {
            SQLiteDatabase db = this.getWritableDatabase();
            Budget existing = getBudget(budget.getMonth(), budget.getYear());

            ContentValues values = new ContentValues();
            values.put(COL_MONTHLY_LIMIT, budget.getMonthlyLimit());
            values.put(COL_MONTH, budget.getMonth());
            values.put(COL_YEAR, budget.getYear());

            if (existing != null) {
                int updated = db.update(
                        TABLE_BUDGETS,
                        values,
                        COL_MONTH + " = ? AND " + COL_YEAR + " = ?",
                        new String[]{String.valueOf(budget.getMonth()), String.valueOf(budget.getYear())}
                );
                result = updated > 0 ? existing.getBudgetId() : -1;
            } else {
                result = db.insert(TABLE_BUDGETS, null, values);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error adding/updating budget", e);
        }
        return result;
    }

    /**
     * Retrieves the budget for a specific month (1-12) and year.
     */
    public Budget getBudget(int month, int year) {
        Budget budget = null;
        String query = "SELECT * FROM " + TABLE_BUDGETS
                + " WHERE " + COL_MONTH + " = ? AND " + COL_YEAR + " = ?";
        Cursor cursor = null;
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            cursor = db.rawQuery(query, new String[]{String.valueOf(month), String.valueOf(year)});
            if (cursor.moveToFirst()) {
                budget = cursorToBudget(cursor);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error retrieving budget for " + month + "/" + year, e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return budget;
    }

    /**
     * Retrieves all saved monthly budgets ordered by year and month descending.
     */
    public List<Budget> getAllBudgets() {
        List<Budget> budgets = new ArrayList<>();
        String query = "SELECT * FROM " + TABLE_BUDGETS
                + " ORDER BY " + COL_YEAR + " DESC, " + COL_MONTH + " DESC";
        Cursor cursor = null;
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            cursor = db.rawQuery(query, null);
            if (cursor.moveToFirst()) {
                do {
                    budgets.add(cursorToBudget(cursor));
                } while (cursor.moveToNext());
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error retrieving all budgets", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return budgets;
    }

    // ==================== ANALYTICS OPERATIONS ====================

    /**
     * Calculates the grand total of all recorded expenses.
     */
    public double getTotalExpenses() {
        double total = 0.0;
        String query = "SELECT COALESCE(SUM(" + COL_AMOUNT + "), 0) FROM " + TABLE_EXPENSES;
        Cursor cursor = null;
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            cursor = db.rawQuery(query, null);
            if (cursor.moveToFirst()) {
                total = cursor.getDouble(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error calculating total expenses", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return total;
    }

    /**
     * Calculates total expenses for a given month (1-12) and year.
     * Expects expense_date in yyyy-MM-dd format.
     */
    public double getMonthlyExpenses(int month, int year) {
        double total = 0.0;
        String monthPrefix = String.format(Locale.US, "%04d-%02d-%%", year, month);
        String query = "SELECT COALESCE(SUM(" + COL_AMOUNT + "), 0) FROM " + TABLE_EXPENSES
                + " WHERE " + COL_EXPENSE_DATE + " LIKE ?";
        Cursor cursor = null;
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            cursor = db.rawQuery(query, new String[]{monthPrefix});
            if (cursor.moveToFirst()) {
                total = cursor.getDouble(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error calculating monthly expenses for " + month + "/" + year, e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return total;
    }

    /**
     * Returns a map of category -> total spent, ordered from highest to lowest.
     */
    public Map<String, Double> getCategoryWiseExpenses() {
        Map<String, Double> categoryTotals = new LinkedHashMap<>();
        String query = "SELECT " + COL_CATEGORY + ", COALESCE(SUM(" + COL_AMOUNT + "), 0) AS total"
                + " FROM " + TABLE_EXPENSES
                + " GROUP BY " + COL_CATEGORY
                + " ORDER BY total DESC";
        Cursor cursor = null;
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            cursor = db.rawQuery(query, null);
            if (cursor.moveToFirst()) {
                do {
                    String category = cursor.getString(0);
                    double total = cursor.getDouble(1);
                    categoryTotals.put(category, total);
                } while (cursor.moveToNext());
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error calculating category-wise expenses", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return categoryTotals;
    }

    /**
     * Returns a chronological map of YYYY-MM -> total spending across all recorded months.
     */
    public Map<String, Double> getAllMonthlyTotals() {
        Map<String, Double> monthlyTotals = new LinkedHashMap<>();
        String query = "SELECT substr(" + COL_EXPENSE_DATE + ", 1, 7) AS month_key, "
                + "COALESCE(SUM(" + COL_AMOUNT + "), 0) AS total"
                + " FROM " + TABLE_EXPENSES
                + " GROUP BY month_key"
                + " ORDER BY month_key ASC";
        Cursor cursor = null;
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            cursor = db.rawQuery(query, null);
            if (cursor.moveToFirst()) {
                do {
                    String monthKey = cursor.getString(0);
                    double total = cursor.getDouble(1);
                    if (monthKey != null && !monthKey.isEmpty()) {
                        monthlyTotals.put(monthKey, total);
                    }
                } while (cursor.moveToNext());
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error calculating monthly totals", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return monthlyTotals;
    }

    /**
     * Retrieves the most recent expenses up to the specified limit.
     */
    public List<Expense> getRecentExpenses(int limit) {
        List<Expense> expenses = new ArrayList<>();
        String query = "SELECT * FROM " + TABLE_EXPENSES
                + " ORDER BY " + COL_EXPENSE_DATE + " DESC, " + COL_EXPENSE_ID + " DESC"
                + " LIMIT ?";
        Cursor cursor = null;
        try {
            SQLiteDatabase db = this.getReadableDatabase();
            cursor = db.rawQuery(query, new String[]{String.valueOf(limit)});
            if (cursor.moveToFirst()) {
                do {
                    expenses.add(cursorToExpense(cursor));
                } while (cursor.moveToNext());
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "Error retrieving recent expenses", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return expenses;
    }

    // ==================== HELPER MAPPERS ====================

    private Expense cursorToExpense(Cursor cursor) {
        return new Expense(
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_EXPENSE_ID)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(COL_AMOUNT)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPENSE_DATE))
        );
    }

    private Budget cursorToBudget(Cursor cursor) {
        return new Budget(
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_BUDGET_ID)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(COL_MONTHLY_LIMIT)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_MONTH)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_YEAR))
        );
    }
}
