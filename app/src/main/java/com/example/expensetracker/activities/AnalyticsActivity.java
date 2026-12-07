package com.example.expensetracker.activities;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.expensetracker.R;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.utils.Constants;
import com.example.expensetracker.utils.ExpenseCalculator;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Analytics screen displaying category-wise spending, monthly comparisons,
 * highest spending month, and MPAndroidChart Pie, Bar, and Line visualizations.
 */
public class AnalyticsActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;

    private TextView tvCurrentMonthTotal;
    private TextView tvPreviousMonthTotal;
    private TextView tvMonthComparison;
    private TextView tvHighestMonth;
    private PieChart pieChartCategories;
    private BarChart barChartMonthly;
    private LineChart lineChartTrends;
    private LinearLayout llAnalyticsCategories;

    private final ValueFormatter rupeeFormatter = new ValueFormatter() {
        @Override
        public String getFormattedValue(float value) {
            return String.format(Locale.US, "₹%.0f", value);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analytics);

        databaseHelper = new DatabaseHelper(this);

        tvCurrentMonthTotal = findViewById(R.id.tvCurrentMonthTotal);
        tvPreviousMonthTotal = findViewById(R.id.tvPreviousMonthTotal);
        tvMonthComparison = findViewById(R.id.tvMonthComparison);
        tvHighestMonth = findViewById(R.id.tvHighestMonth);
        pieChartCategories = findViewById(R.id.pieChartCategories);
        barChartMonthly = findViewById(R.id.barChartMonthly);
        lineChartTrends = findViewById(R.id.lineChartTrends);
        llAnalyticsCategories = findViewById(R.id.llAnalyticsCategories);

        setupBottomNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAnalytics();
    }

    private void loadAnalytics() {
        Calendar now = Calendar.getInstance();
        int curMonth = now.get(Calendar.MONTH) + 1;
        int curYear = now.get(Calendar.YEAR);

        Calendar prev = (Calendar) now.clone();
        prev.add(Calendar.MONTH, -1);
        int prevMonth = prev.get(Calendar.MONTH) + 1;
        int prevYear = prev.get(Calendar.YEAR);

        double currentTotal = databaseHelper.getMonthlyExpenses(curMonth, curYear);
        double previousTotal = databaseHelper.getMonthlyExpenses(prevMonth, prevYear);

        tvCurrentMonthTotal.setText(Constants.formatCurrency(currentTotal));
        tvPreviousMonthTotal.setText(Constants.formatCurrency(previousTotal));

        double diff = currentTotal - previousTotal;
        if (previousTotal == 0 && currentTotal == 0) {
            tvMonthComparison.setText("Month Comparison: No expenses recorded yet.");
            tvMonthComparison.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        } else if (diff > 0) {
            tvMonthComparison.setText("Up by " + Constants.formatCurrency(diff) + " vs previous month");
            tvMonthComparison.setTextColor(ContextCompat.getColor(this, R.color.danger));
        } else if (diff < 0) {
            tvMonthComparison.setText("Down by " + Constants.formatCurrency(Math.abs(diff)) + " vs previous month");
            tvMonthComparison.setTextColor(ContextCompat.getColor(this, R.color.success));
        } else {
            tvMonthComparison.setText("Same spending as previous month.");
            tvMonthComparison.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        }

        Map<String, Double> monthlyTotals = databaseHelper.getAllMonthlyTotals();
        updateHighestMonth(monthlyTotals);
        setupPieChart(databaseHelper.getCategoryWiseExpenses());
        setupBarAndLineCharts(monthlyTotals);
        populateCategoryBreakdown(databaseHelper.getCategoryWiseExpenses(), databaseHelper.getTotalExpenses());
    }

    private void updateHighestMonth(Map<String, Double> monthlyTotals) {
        if (monthlyTotals.isEmpty()) {
            tvHighestMonth.setText("Highest Spending Month: N/A");
            return;
        }
        String bestMonth = "";
        double bestAmount = -1;
        for (Map.Entry<String, Double> entry : monthlyTotals.entrySet()) {
            if (entry.getValue() > bestAmount) {
                bestAmount = entry.getValue();
                bestMonth = entry.getKey();
            }
        }
        tvHighestMonth.setText("Highest Spending Month: " + bestMonth + " (" + Constants.formatCurrency(bestAmount) + ")");
    }

    private void setupPieChart(Map<String, Double> categoryTotals) {
        pieChartCategories.setNoDataText("No category data available.");
        if (categoryTotals.isEmpty()) {
            pieChartCategories.clear();
            return;
        }

        List<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Double> entry : categoryTotals.entrySet()) {
            if (entry.getValue() > 0) {
                entries.add(new PieEntry(entry.getValue().floatValue(), entry.getKey()));
            }
        }

        if (entries.isEmpty()) {
            pieChartCategories.clear();
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(11f);
        dataSet.setValueFormatter(rupeeFormatter);

        PieData data = new PieData(dataSet);
        pieChartCategories.setData(data);
        pieChartCategories.getDescription().setEnabled(false);
        pieChartCategories.setCenterText("Expenses");
        pieChartCategories.setCenterTextSize(14f);
        pieChartCategories.setEntryLabelColor(Color.DKGRAY);
        pieChartCategories.setEntryLabelTextSize(11f);
        pieChartCategories.animateY(600);
        pieChartCategories.invalidate();
    }

    private void setupBarAndLineCharts(Map<String, Double> monthlyTotals) {
        barChartMonthly.setNoDataText("No monthly data available.");
        lineChartTrends.setNoDataText("No trend data available.");

        if (monthlyTotals.isEmpty()) {
            barChartMonthly.clear();
            lineChartTrends.clear();
            return;
        }

        List<String> labels = new ArrayList<>();
        List<BarEntry> barEntries = new ArrayList<>();
        List<Entry> lineEntries = new ArrayList<>();

        int index = 0;
        for (Map.Entry<String, Double> entry : monthlyTotals.entrySet()) {
            labels.add(entry.getKey());
            float val = entry.getValue().floatValue();
            barEntries.add(new BarEntry(index, val));
            lineEntries.add(new Entry(index, val));
            index++;
        }

        // Bar Chart
        BarDataSet barDataSet = new BarDataSet(barEntries, "Monthly Spending (₹)");
        barDataSet.setColor(ContextCompat.getColor(this, R.color.primary));
        barDataSet.setValueTextSize(10f);
        barDataSet.setValueFormatter(rupeeFormatter);

        BarData barData = new BarData(barDataSet);
        barChartMonthly.setData(barData);
        barChartMonthly.getDescription().setEnabled(false);
        barChartMonthly.getAxisRight().setEnabled(false);
        barChartMonthly.getAxisLeft().setValueFormatter(rupeeFormatter);

        XAxis barXAxis = barChartMonthly.getXAxis();
        barXAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        barXAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        barXAxis.setGranularity(1f);
        barChartMonthly.animateY(600);
        barChartMonthly.invalidate();

        // Line Chart
        LineDataSet lineDataSet = new LineDataSet(lineEntries, "Spending Trend (₹)");
        int accentColor = ContextCompat.getColor(this, R.color.accent);
        lineDataSet.setColor(accentColor);
        lineDataSet.setCircleColor(accentColor);
        lineDataSet.setLineWidth(2.5f);
        lineDataSet.setCircleRadius(4f);
        lineDataSet.setValueTextSize(10f);
        lineDataSet.setValueFormatter(rupeeFormatter);

        LineData lineData = new LineData(lineDataSet);
        lineChartTrends.setData(lineData);
        lineChartTrends.getDescription().setEnabled(false);
        lineChartTrends.getAxisRight().setEnabled(false);
        lineChartTrends.getAxisLeft().setValueFormatter(rupeeFormatter);

        XAxis lineXAxis = lineChartTrends.getXAxis();
        lineXAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        lineXAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        lineXAxis.setGranularity(1f);
        lineChartTrends.animateX(600);
        lineChartTrends.invalidate();
    }

    private void populateCategoryBreakdown(Map<String, Double> categoryTotals, double grandTotal) {
        llAnalyticsCategories.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (String category : Constants.CATEGORIES) {
            Double val = categoryTotals.get(category);
            double amount = val != null ? val : 0.0;
            double pct = ExpenseCalculator.calculateCategoryPercentage(amount, grandTotal);

            View row = inflater.inflate(R.layout.item_category_summary, llAnalyticsCategories, false);
            TextView tvName = row.findViewById(R.id.tvCategoryName);
            TextView tvAmount = row.findViewById(R.id.tvCategoryAmount);
            ProgressBar pbShare = row.findViewById(R.id.pbCategoryShare);

            tvName.setText(category);
            tvAmount.setText(String.format(Locale.US, "%s (%.1f%%)",
                    Constants.formatCurrency(amount), pct));
            pbShare.setProgress((int) Math.min(100, Math.round(pct)));

            llAnalyticsCategories.addView(row);
        }
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        bottomNav.setSelectedItemId(R.id.nav_analytics);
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
}
