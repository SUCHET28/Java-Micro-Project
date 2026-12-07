package com.example.expensetracker.activities;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensetracker.R;
import com.example.expensetracker.adapters.ExpenseAdapter;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Budget;
import com.example.expensetracker.models.Expense;
import com.example.expensetracker.utils.AppExecutors;
import com.example.expensetracker.utils.BudgetNotificationHelper;
import com.example.expensetracker.utils.Constants;
import com.example.expensetracker.utils.ExpenseCalculator;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Dynamic Dashboard displaying SQLite-backed totals, monthly spending,
 * remaining budget, budget utilization, recent transactions, and category summary.
 */
public class MainActivity extends AppCompatActivity implements ExpenseAdapter.OnExpenseActionListener {

    private static final int RECENT_LIMIT = 5;

    private DatabaseHelper databaseHelper;
    private ExpenseAdapter expenseAdapter;

    private TextView tvCurrentMonthLabel;
    private TextView tvTotalExpenses;
    private TextView tvMonthlySpending;
    private TextView tvRemainingBudget;
    private TextView tvBudgetUtilization;
    private TextView tvBudgetSummary;
    private ProgressBar pbBudgetUtilization;
    private TextView tvEmptyRecent;
    private RecyclerView rvRecentExpenses;
    private TextView tvEmptyCategories;
    private LinearLayout llCategorySummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        databaseHelper = new DatabaseHelper(this);

        tvCurrentMonthLabel = findViewById(R.id.tvCurrentMonthLabel);
        tvTotalExpenses = findViewById(R.id.tvTotalExpenses);
        tvMonthlySpending = findViewById(R.id.tvMonthlySpending);
        tvRemainingBudget = findViewById(R.id.tvRemainingBudget);
        tvBudgetUtilization = findViewById(R.id.tvBudgetUtilization);
        tvBudgetSummary = findViewById(R.id.tvBudgetSummary);
        pbBudgetUtilization = findViewById(R.id.pbBudgetUtilization);
        tvEmptyRecent = findViewById(R.id.tvEmptyRecent);
        rvRecentExpenses = findViewById(R.id.rvRecentExpenses);
        tvEmptyCategories = findViewById(R.id.tvEmptyCategories);
        llCategorySummary = findViewById(R.id.llCategorySummary);

        TextView tvViewAll = findViewById(R.id.tvViewAll);
        FloatingActionButton fabAddExpense = findViewById(R.id.fabAddExpense);
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);

        rvRecentExpenses.setLayoutManager(new LinearLayoutManager(this));
        expenseAdapter = new ExpenseAdapter(null, this);
        rvRecentExpenses.setAdapter(expenseAdapter);

        fabAddExpense.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AddExpenseActivity.class)));

        tvViewAll.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, ExpenseHistoryActivity.class));
            overridePendingTransition(0, 0);
        });

        setupBottomNavigation(bottomNav);
        BudgetNotificationHelper.requestNotificationPermissionIfNeeded(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboardData();
        BudgetNotificationHelper.checkAndNotify(this, databaseHelper);
    }

    private void loadDashboardData() {
        Calendar now = Calendar.getInstance();
        int currentMonth = now.get(Calendar.MONTH) + 1;
        int currentYear = now.get(Calendar.YEAR);
        String monthName = new SimpleDateFormat("MMMM yyyy", Locale.US).format(now.getTime());

        AppExecutors.getInstance().executeDiskIO(() -> {
            double totalExpenses = databaseHelper.getTotalExpenses();
            double monthlySpending = databaseHelper.getMonthlyExpenses(currentMonth, currentYear);
            Budget budget = databaseHelper.getBudget(currentMonth, currentYear);
            List<Expense> recent = databaseHelper.getRecentExpenses(RECENT_LIMIT);
            Map<String, Double> categoryTotals = databaseHelper.getCategoryWiseExpenses();

            AppExecutors.getInstance().postOnMainThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                tvCurrentMonthLabel.setText(monthName);
                tvTotalExpenses.setText(Constants.formatCurrency(totalExpenses));
                tvMonthlySpending.setText(Constants.formatCurrency(monthlySpending));

                updateBudgetSection(budget, monthlySpending);
                updateRecentTransactions(recent);
                updateCategorySummary(categoryTotals, totalExpenses);
            });
        });
    }

    private void updateBudgetSection(Budget budget, double monthlySpending) {
        if (budget == null || budget.getMonthlyLimit() <= 0) {
            tvRemainingBudget.setText("Not set");
            tvRemainingBudget.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            tvBudgetUtilization.setText("0.0%");
            tvBudgetUtilization.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            pbBudgetUtilization.setProgress(0);
            tvBudgetSummary.setText("Set a monthly budget in the Budget tab.");
            return;
        }

        double limit = budget.getMonthlyLimit();
        double remaining = ExpenseCalculator.calculateRemainingBudget(limit, monthlySpending);
        double utilization = ExpenseCalculator.calculateBudgetUtilization(limit, monthlySpending);

        int statusColor;
        if (utilization >= 100.0) {
            statusColor = ContextCompat.getColor(this, R.color.danger);
        } else if (utilization >= 75.0) {
            statusColor = ContextCompat.getColor(this, R.color.warning);
        } else {
            statusColor = ContextCompat.getColor(this, R.color.accent);
        }

        if (remaining < 0) {
            tvRemainingBudget.setText("Exceeded by " + Constants.formatCurrency(Math.abs(remaining)));
        } else {
            tvRemainingBudget.setText(Constants.formatCurrency(remaining));
        }
        tvRemainingBudget.setTextColor(statusColor);

        tvBudgetUtilization.setText(String.format(Locale.US, "%.1f%%", utilization));
        tvBudgetUtilization.setTextColor(statusColor);

        int cappedProgress = (int) Math.min(100, Math.round(utilization));
        pbBudgetUtilization.setProgress(cappedProgress);
        pbBudgetUtilization.setProgressTintList(ColorStateList.valueOf(statusColor));

        tvBudgetSummary.setText(
                Constants.formatCurrency(monthlySpending) + " spent of " + Constants.formatCurrency(limit)
        );
    }

    private void updateRecentTransactions(List<Expense> recent) {
        expenseAdapter.updateData(recent);

        if (recent.isEmpty()) {
            tvEmptyRecent.setVisibility(View.VISIBLE);
            rvRecentExpenses.setVisibility(View.GONE);
        } else {
            tvEmptyRecent.setVisibility(View.GONE);
            rvRecentExpenses.setVisibility(View.VISIBLE);
        }
    }

    private void updateCategorySummary(Map<String, Double> categoryTotals, double totalExpenses) {
        llCategorySummary.removeAllViews();

        if (categoryTotals.isEmpty() || totalExpenses <= 0) {
            tvEmptyCategories.setVisibility(View.VISIBLE);
            return;
        }
        tvEmptyCategories.setVisibility(View.GONE);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (String category : Constants.CATEGORIES) {
            Double catValue = categoryTotals.get(category);
            double amount = catValue != null ? catValue : 0.0;
            double percentage = ExpenseCalculator.calculateCategoryPercentage(amount, totalExpenses);

            View row = inflater.inflate(R.layout.item_category_summary, llCategorySummary, false);
            TextView tvName = row.findViewById(R.id.tvCategoryName);
            TextView tvAmount = row.findViewById(R.id.tvCategoryAmount);
            ProgressBar pbShare = row.findViewById(R.id.pbCategoryShare);

            tvName.setText(category);
            tvAmount.setText(String.format(Locale.US, "%s (%.1f%%)",
                    Constants.formatCurrency(amount), percentage));
            pbShare.setProgress((int) Math.min(100, Math.round(percentage)));

            llCategorySummary.addView(row);
        }
    }

    private void setupBottomNavigation(BottomNavigationView bottomNav) {
        bottomNav.setSelectedItemId(R.id.nav_dashboard);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                return true;
            } else if (id == R.id.nav_history) {
                startActivity(new Intent(this, ExpenseHistoryActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_analytics) {
                startActivity(new Intent(this, AnalyticsActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_budget) {
                startActivity(new Intent(this, BudgetActivity.class));
                overridePendingTransition(0, 0);
                return true;
            }
            return false;
        });
    }

    @Override
    public void onEditClick(Expense expense) {
        Intent intent = new Intent(this, EditExpenseActivity.class);
        intent.putExtra(Constants.EXTRA_EXPENSE_ID, expense.getExpenseId());
        startActivity(intent);
    }

    @Override
    public void onDeleteClick(Expense expense) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.delete_confirm, (dialog, which) -> {
                    int deleted = databaseHelper.deleteExpense(expense.getExpenseId());
                    if (deleted > 0) {
                        Toast.makeText(this, "Expense deleted", Toast.LENGTH_SHORT).show();
                        loadDashboardData();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
