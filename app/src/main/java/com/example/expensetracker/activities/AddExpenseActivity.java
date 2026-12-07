package com.example.expensetracker.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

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
 * Screen for adding a new expense with validation and SQLite persistence.
 */
public class AddExpenseActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;
    private TextInputEditText etAmount;
    private Spinner spinnerCategory;
    private TextInputEditText etDate;
    private TextInputEditText etDescription;

    private final Calendar selectedCalendar = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        databaseHelper = new DatabaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        etAmount = findViewById(R.id.etAmount);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        etDate = findViewById(R.id.etDate);
        etDescription = findViewById(R.id.etDescription);
        MaterialButton btnSave = findViewById(R.id.btnSaveExpense);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                Constants.CATEGORIES
        );
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);

        etDate.setText(Constants.getTodayDate());
        etDate.setOnClickListener(v -> showDatePicker());

        btnSave.setOnClickListener(v -> saveExpense());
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

    private void saveExpense() {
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

        Expense expense = new Expense(amount, category, descriptionText, dateText);
        long insertedId = databaseHelper.addExpense(expense);

        if (insertedId != -1) {
            Toast.makeText(this, "Expense saved successfully", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Failed to save expense", Toast.LENGTH_SHORT).show();
        }
    }
}
