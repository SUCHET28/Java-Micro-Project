package com.example.expensetracker.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.expensetracker.R;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Expense;
import com.example.expensetracker.utils.Constants;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Calendar;
import java.util.Locale;

/**
 * Screen for editing or deleting an existing expense record.
 */
public class EditExpenseActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;
    private TextInputEditText etAmount;
    private Spinner spinnerCategory;
    private TextInputEditText etDate;
    private TextInputEditText etDescription;

    private int expenseId = -1;
    private final Calendar selectedCalendar = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_expense);

        databaseHelper = new DatabaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        etAmount = findViewById(R.id.etAmount);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        etDate = findViewById(R.id.etDate);
        etDescription = findViewById(R.id.etDescription);
        MaterialButton btnUpdate = findViewById(R.id.btnUpdateExpense);
        MaterialButton btnDelete = findViewById(R.id.btnDeleteExpense);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                Constants.CATEGORIES
        );
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);

        expenseId = getIntent().getIntExtra(Constants.EXTRA_EXPENSE_ID, -1);
        if (expenseId == -1) {
            Toast.makeText(this, "Invalid expense record", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadExpenseDetails();

        etDate.setOnClickListener(v -> showDatePicker());
        btnUpdate.setOnClickListener(v -> updateExpense());
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    private void loadExpenseDetails() {
        Expense expense = databaseHelper.getExpenseById(expenseId);
        if (expense == null) {
            Toast.makeText(this, "Expense not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        etAmount.setText(String.format(Locale.US, "%.2f", expense.getAmount()));
        etDate.setText(expense.getExpenseDate());
        etDescription.setText(expense.getDescription() != null ? expense.getDescription() : "");

        for (int i = 0; i < Constants.CATEGORIES.length; i++) {
            if (Constants.CATEGORIES[i].equalsIgnoreCase(expense.getCategory())) {
                spinnerCategory.setSelection(i);
                break;
            }
        }

        String[] parts = expense.getExpenseDate().split("-");
        if (parts.length == 3) {
            try {
                int y = Integer.parseInt(parts[0]);
                int m = Integer.parseInt(parts[1]) - 1;
                int d = Integer.parseInt(parts[2]);
                selectedCalendar.set(y, m, d);
            } catch (NumberFormatException ignored) {
            }
        }
    }

    private void showDatePicker() {
        int year = selectedCalendar.get(Calendar.YEAR);
        int month = selectedCalendar.get(Calendar.MONTH);
        int day = selectedCalendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
            selectedCalendar.set(y, m, d);
            String formatted = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
            etDate.setText(formatted);
        }, year, month, day);
        dialog.show();
    }

    private void updateExpense() {
        String amountText = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";
        String dateText = etDate.getText() != null ? etDate.getText().toString().trim() : "";
        String descriptionText = etDescription.getText() != null ? etDescription.getText().toString().trim() : "";
        String category = spinnerCategory.getSelectedItem() != null
                ? spinnerCategory.getSelectedItem().toString()
                : Constants.CATEGORIES[0];

        if (amountText.isEmpty()) {
            etAmount.setError("Please enter an amount");
            etAmount.requestFocus();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            etAmount.setError("Enter a valid number");
            etAmount.requestFocus();
            return;
        }

        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0 || amount > 100_000_000.0) {
            etAmount.setError("Enter an amount between 0.01 and 10,00,00,000");
            etAmount.requestFocus();
            return;
        }

        if (dateText.isEmpty()) {
            Toast.makeText(this, "Please select a date", Toast.LENGTH_SHORT).show();
            return;
        }

        Expense updated = new Expense(expenseId, amount, category, descriptionText, dateText);
        int rows = databaseHelper.updateExpense(updated);

        if (rows > 0) {
            Toast.makeText(this, "Expense updated successfully", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Failed to update expense", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.delete_confirm, (dialog, which) -> {
                    int deleted = databaseHelper.deleteExpense(expenseId);
                    if (deleted > 0) {
                        Toast.makeText(this, "Expense deleted", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Failed to delete expense", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
