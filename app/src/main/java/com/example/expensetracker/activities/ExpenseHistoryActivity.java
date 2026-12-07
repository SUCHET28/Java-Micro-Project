package com.example.expensetracker.activities;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensetracker.R;
import com.example.expensetracker.adapters.ExpenseAdapter;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Expense;
import com.example.expensetracker.utils.AppExecutors;
import com.example.expensetracker.utils.Constants;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Screen displaying all saved expenses with search, category filter, date filter,
 * sorting (newest/oldest/amount), edit, and delete support.
 */
public class ExpenseHistoryActivity extends AppCompatActivity implements ExpenseAdapter.OnExpenseActionListener {

    private static final String ALL_CATEGORIES = "All Categories";
    private static final String[] SORT_OPTIONS = new String[]{
            "Newest First",
            "Oldest First",
            "Highest Amount",
            "Lowest Amount"
    };

    private DatabaseHelper databaseHelper;
    private ExpenseAdapter expenseAdapter;

    private TextInputEditText etSearch;
    private Spinner spinnerFilterCategory;
    private Spinner spinnerSort;
    private MaterialButton btnFilterDate;
    private TextView tvEmptyHistory;
    private RecyclerView rvExpenseHistory;

    private List<Expense> allExpenses = new ArrayList<>();
    private String selectedDateFilter = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_history);

        databaseHelper = new DatabaseHelper(this);

        etSearch = findViewById(R.id.etSearch);
        spinnerFilterCategory = findViewById(R.id.spinnerFilterCategory);
        spinnerSort = findViewById(R.id.spinnerSort);
        btnFilterDate = findViewById(R.id.btnFilterDate);
        MaterialButton btnClearFilters = findViewById(R.id.btnClearFilters);
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory);
        rvExpenseHistory = findViewById(R.id.rvExpenseHistory);
        FloatingActionButton fabAddExpense = findViewById(R.id.fabAddExpense);
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);

        rvExpenseHistory.setLayoutManager(new LinearLayoutManager(this));
        expenseAdapter = new ExpenseAdapter(new ArrayList<>(), this);
        rvExpenseHistory.setAdapter(expenseAdapter);

        setupCategorySpinner();
        setupSortSpinner();
        setupSearchAndButtons(btnClearFilters, fabAddExpense);
        setupBottomNavigation(bottomNav);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAllExpenses();
    }

    private void setupCategorySpinner() {
        List<String> filterCategories = new ArrayList<>();
        filterCategories.add(ALL_CATEGORIES);
        Collections.addAll(filterCategories, Constants.CATEGORIES);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                filterCategories
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilterCategory.setAdapter(adapter);
        spinnerFilterCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupSortSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                SORT_OPTIONS
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSort.setAdapter(adapter);
        spinnerSort.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applyFilters();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupSearchAndButtons(MaterialButton btnClearFilters, FloatingActionButton fabAddExpense) {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnFilterDate.setOnClickListener(v -> showDateFilterDialog());

        btnClearFilters.setOnClickListener(v -> {
            etSearch.setText("");
            spinnerFilterCategory.setSelection(0);
            spinnerSort.setSelection(0);
            selectedDateFilter = "";
            btnFilterDate.setText(R.string.filter_date);
            applyFilters();
        });

        fabAddExpense.setOnClickListener(v ->
                startActivity(new Intent(this, AddExpenseActivity.class)));
    }

    private void showDateFilterDialog() {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
            selectedDateFilter = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
            btnFilterDate.setText(selectedDateFilter);
            applyFilters();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private void loadAllExpenses() {
        AppExecutors.getInstance().executeDiskIO(() -> {
            List<Expense> loaded = databaseHelper.getAllExpenses();
            AppExecutors.getInstance().postOnMainThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                allExpenses = loaded;
                applyFilters();
            });
        });
    }

    private void applyFilters() {
        String query = etSearch.getText() != null
                ? etSearch.getText().toString().trim().toLowerCase(Locale.US)
                : "";
        String selectedCategory = spinnerFilterCategory.getSelectedItem() != null
                ? spinnerFilterCategory.getSelectedItem().toString()
                : ALL_CATEGORIES;

        List<Expense> filtered = new ArrayList<>();
        for (Expense expense : allExpenses) {
            boolean matchesCategory = ALL_CATEGORIES.equals(selectedCategory)
                    || expense.getCategory().equalsIgnoreCase(selectedCategory);

            boolean matchesDate = selectedDateFilter.isEmpty()
                    || expense.getExpenseDate().equals(selectedDateFilter);

            String desc = expense.getDescription() != null
                    ? expense.getDescription().toLowerCase(Locale.US)
                    : "";
            String cat = expense.getCategory().toLowerCase(Locale.US);
            boolean matchesQuery = query.isEmpty() || desc.contains(query) || cat.contains(query);

            if (matchesCategory && matchesDate && matchesQuery) {
                filtered.add(expense);
            }
        }

        int sortPos = spinnerSort.getSelectedItemPosition();
        switch (sortPos) {
            case 1: // Oldest First
                Collections.sort(filtered, Comparator
                        .comparing(Expense::getExpenseDate)
                        .thenComparingInt(Expense::getExpenseId));
                break;
            case 2: // Highest Amount
                Collections.sort(filtered, (a, b) -> Double.compare(b.getAmount(), a.getAmount()));
                break;
            case 3: // Lowest Amount
                Collections.sort(filtered, Comparator.comparingDouble(Expense::getAmount));
                break;
            case 0: // Newest First (default)
            default:
                Collections.sort(filtered, (a, b) -> {
                    int dateCmp = b.getExpenseDate().compareTo(a.getExpenseDate());
                    return dateCmp != 0 ? dateCmp : Integer.compare(b.getExpenseId(), a.getExpenseId());
                });
                break;
        }

        expenseAdapter.updateData(filtered);
        if (filtered.isEmpty()) {
            tvEmptyHistory.setVisibility(View.VISIBLE);
            rvExpenseHistory.setVisibility(View.GONE);
        } else {
            tvEmptyHistory.setVisibility(View.GONE);
            rvExpenseHistory.setVisibility(View.VISIBLE);
        }
    }

    private void setupBottomNavigation(BottomNavigationView bottomNav) {
        bottomNav.setSelectedItemId(R.id.nav_history);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dashboard) {
                startActivity(new Intent(this, MainActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (id == R.id.nav_history) {
                return true;
            } else if (id == R.id.nav_analytics) {
                startActivity(new Intent(this, AnalyticsActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (id == R.id.nav_budget) {
                startActivity(new Intent(this, BudgetActivity.class));
                overridePendingTransition(0, 0);
                finish();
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
                        loadAllExpenses();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
