package com.example.expensetracker.activities;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.example.expensetracker.R;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Budget;
import com.example.expensetracker.utils.BudgetNotificationHelper;
import com.example.expensetracker.utils.Constants;
import com.example.expensetracker.utils.ExpenseCalculator;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Budget Management screen allowing users to set/update monthly budgets by month and year,
 * view utilization progress, status messages, and receive threshold alerts.
 */
public class BudgetActivity extends AppCompatActivity {

    private static final String[] MONTHS = new String[]{
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    };

    private DatabaseHelper databaseHelper;
    private CardView cardBudgetAlert;
    private TextView tvBudgetAlertBanner;
    private TextView tvSelectedPeriod;
    private TextView tvBudgetLimit;
    private TextView tvBudgetSpent;
    private TextView tvBudgetRemaining;
    private TextView tvBudgetPercent;
    private ProgressBar pbBudgetProgress;
    private TextView tvBudgetStatusMessage;
    private Spinner spinnerMonth;
    private Spinner spinnerYear;
    private TextInputEditText etBudgetLimit;

    private final List<Integer> years = new ArrayList<>();
    private int selectedMonth;
    private int selectedYear;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget);

        databaseHelper = new DatabaseHelper(this);

        cardBudgetAlert = findViewById(R.id.cardBudgetAlert);
        tvBudgetAlertBanner = findViewById(R.id.tvBudgetAlertBanner);
        tvSelectedPeriod = findViewById(R.id.tvSelectedPeriod);
        tvBudgetLimit = findViewById(R.id.tvBudgetLimit);
        tvBudgetSpent = findViewById(R.id.tvBudgetSpent);
        tvBudgetRemaining = findViewById(R.id.tvBudgetRemaining);
        tvBudgetPercent = findViewById(R.id.tvBudgetPercent);
        pbBudgetProgress = findViewById(R.id.pbBudgetProgress);
        tvBudgetStatusMessage = findViewById(R.id.tvBudgetStatusMessage);
        spinnerMonth = findViewById(R.id.spinnerMonth);
        spinnerYear = findViewById(R.id.spinnerYear);
        etBudgetLimit = findViewById(R.id.etBudgetLimit);
        MaterialButton btnSaveBudget = findViewById(R.id.btnSaveBudget);

        setupMonthYearSpinners();
        btnSaveBudget.setOnClickListener(v -> saveBudget());
        setupBottomNavigation();

        BudgetNotificationHelper.requestNotificationPermissionIfNeeded(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBudgetOverview();
    }

    private void setupMonthYearSpinners() {
        Calendar now = Calendar.getInstance();
        selectedMonth = now.get(Calendar.MONTH) + 1;
        selectedYear = now.get(Calendar.YEAR);

        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, MONTHS);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonth.setAdapter(monthAdapter);
        spinnerMonth.setSelection(selectedMonth - 1);

        for (int y = selectedYear - 1; y <= selectedYear + 2; y++) {
            years.add(y);
        }
        ArrayAdapter<Integer> yearAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, years);
        yearAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerYear.setAdapter(yearAdapter);
        spinnerYear.setSelection(1); // current year

        AdapterView.OnItemSelectedListener periodListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedMonth = spinnerMonth.getSelectedItemPosition() + 1;
                selectedYear = years.get(spinnerYear.getSelectedItemPosition());
                loadBudgetOverview();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        spinnerMonth.setOnItemSelectedListener(periodListener);
        spinnerYear.setOnItemSelectedListener(periodListener);
    }

    private void loadBudgetOverview() {
        tvSelectedPeriod.setText(MONTHS[selectedMonth - 1] + " " + selectedYear + " Budget");

        double spent = databaseHelper.getMonthlyExpenses(selectedMonth, selectedYear);
        tvBudgetSpent.setText(Constants.formatCurrency(spent));

        Budget budget = databaseHelper.getBudget(selectedMonth, selectedYear);
        if (budget == null || budget.getMonthlyLimit() <= 0) {
            tvBudgetLimit.setText("Not set");
            tvBudgetRemaining.setText("N/A");
            tvBudgetRemaining.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            tvBudgetPercent.setText("0.0%");
            tvBudgetPercent.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            pbBudgetProgress.setProgress(0);
            tvBudgetStatusMessage.setText("No budget set for this month.");
            tvBudgetStatusMessage.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            etBudgetLimit.setText("");
            cardBudgetAlert.setVisibility(View.GONE);
            return;
        }

        double limit = budget.getMonthlyLimit();
        double remaining = ExpenseCalculator.calculateRemainingBudget(limit, spent);
        double utilization = ExpenseCalculator.calculateBudgetUtilization(limit, spent);
        String statusMessage = ExpenseCalculator.getBudgetStatusMessage(utilization);

        etBudgetLimit.setText(String.format(Locale.US, "%.2f", limit));
        tvBudgetLimit.setText(Constants.formatCurrency(limit));

        if (remaining < 0) {
            tvBudgetRemaining.setText("Exceeded by " + Constants.formatCurrency(Math.abs(remaining)));
        } else {
            tvBudgetRemaining.setText(Constants.formatCurrency(remaining));
        }

        tvBudgetPercent.setText(String.format(Locale.US, "%.1f%%", utilization));
        pbBudgetProgress.setProgress((int) Math.min(100, Math.round(utilization)));
        tvBudgetStatusMessage.setText(statusMessage);

        int colorRes;
        if (utilization >= 100.0) {
            colorRes = R.color.danger;
            cardBudgetAlert.setVisibility(View.VISIBLE);
            cardBudgetAlert.setCardBackgroundColor(ContextCompat.getColor(this, R.color.danger));
            tvBudgetAlertBanner.setText("Alert: Monthly budget exceeded!");
        } else if (utilization >= 80.0) {
            colorRes = R.color.warning;
            cardBudgetAlert.setVisibility(View.VISIBLE);
            cardBudgetAlert.setCardBackgroundColor(ContextCompat.getColor(this, R.color.warning));
            tvBudgetAlertBanner.setText("Warning: You have used " + String.format(Locale.US, "%.1f%%", utilization) + " of your monthly budget.");
        } else if (utilization >= 50.0) {
            colorRes = R.color.primary;
            cardBudgetAlert.setVisibility(View.GONE);
        } else {
            colorRes = R.color.success;
            cardBudgetAlert.setVisibility(View.GONE);
        }

        int resolvedColor = ContextCompat.getColor(this, colorRes);
        tvBudgetRemaining.setTextColor(resolvedColor);
        tvBudgetPercent.setTextColor(resolvedColor);
        tvBudgetStatusMessage.setTextColor(resolvedColor);
        pbBudgetProgress.setProgressTintList(ColorStateList.valueOf(resolvedColor));
    }

    private void saveBudget() {
        String text = etBudgetLimit.getText() != null ? etBudgetLimit.getText().toString().trim() : "";
        if (text.isEmpty()) {
            etBudgetLimit.setError("Enter a monthly limit");
            etBudgetLimit.requestFocus();
            return;
        }
        double limit;
        try {
            limit = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            etBudgetLimit.setError("Enter a valid number");
            etBudgetLimit.requestFocus();
            return;
        }
        if (Double.isNaN(limit) || Double.isInfinite(limit) || limit <= 0 || limit > 100_000_000.0) {
            etBudgetLimit.setError("Enter a budget between 0.01 and 10,00,00,000");
            etBudgetLimit.requestFocus();
            return;
        }

        long res = databaseHelper.addOrUpdateBudget(new Budget(limit, selectedMonth, selectedYear));
        if (res != -1) {
            Toast.makeText(this, "Monthly budget saved", Toast.LENGTH_SHORT).show();
            loadBudgetOverview();
            BudgetNotificationHelper.checkAndNotify(this, databaseHelper);
        } else {
            Toast.makeText(this, "Failed to save budget", Toast.LENGTH_SHORT).show();
        }
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        bottomNav.setSelectedItemId(R.id.nav_budget);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, MainActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (id == R.id.nav_history) {
                startActivity(new Intent(this, ExpenseHistoryActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (id == R.id.nav_analytics) {
                startActivity(new Intent(this, AnalyticsActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (id == R.id.nav_budget) {
                return true;
            }
            return false;
        });
    }
}
