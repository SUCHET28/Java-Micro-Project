package com.example.expensetracker.utils;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.example.expensetracker.R;
import com.example.expensetracker.activities.BudgetActivity;
import com.example.expensetracker.database.DatabaseHelper;
import com.example.expensetracker.models.Budget;

import java.util.Calendar;
import java.util.Locale;

/**
 * Manages local budget threshold notifications (80% warning and 100% exceeded)
 * while avoiding duplicate notifications for the same threshold in a month.
 */
public final class BudgetNotificationHelper {

    private static final String CHANNEL_ID = "budget_alerts_channel";
    private static final String CHANNEL_NAME = "Budget Alerts";
    private static final String PREFS_NAME = "budget_alert_prefs";
    private static final int NOTIFICATION_ID = 1001;
    public static final int REQUEST_POST_NOTIFICATIONS = 2001;

    private BudgetNotificationHelper() {
    }

    public static void requestNotificationPermissionIfNeeded(Activity activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        activity,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        REQUEST_POST_NOTIFICATIONS
                );
            }
        }
    }

    public static void checkAndNotify(Context context, DatabaseHelper databaseHelper) {
        Calendar now = Calendar.getInstance();
        int month = now.get(Calendar.MONTH) + 1;
        int year = now.get(Calendar.YEAR);

        Budget budget = databaseHelper.getBudget(month, year);
        if (budget == null || budget.getMonthlyLimit() <= 0) {
            return;
        }

        double spent = databaseHelper.getMonthlyExpenses(month, year);
        double utilization = ExpenseCalculator.calculateBudgetUtilization(budget.getMonthlyLimit(), spent);

        int currentThreshold = 0;
        if (utilization >= 100.0) {
            currentThreshold = 100;
        } else if (utilization >= 80.0) {
            currentThreshold = 80;
        }

        String prefKey = String.format(Locale.US, "notified_%04d_%02d", year, month);
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int lastNotifiedThreshold = prefs.getInt(prefKey, 0);

        if (currentThreshold == 0) {
            if (lastNotifiedThreshold != 0) {
                prefs.edit().putInt(prefKey, 0).apply();
            }
            return;
        }

        if (currentThreshold <= lastNotifiedThreshold) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        String title;
        String message;
        if (currentThreshold == 100) {
            title = "Monthly Budget Exceeded";
            message = String.format(Locale.US,
                    "You have spent %s of your %s budget (%.1f%%).",
                    Constants.formatCurrency(spent),
                    Constants.formatCurrency(budget.getMonthlyLimit()),
                    utilization);
        } else {
            title = "Approaching Budget Limit";
            message = String.format(Locale.US,
                    "You have used %.1f%% of your monthly budget (%s of %s).",
                    utilization,
                    Constants.formatCurrency(spent),
                    Constants.formatCurrency(budget.getMonthlyLimit()));
        }

        sendNotification(context, title, message);
        prefs.edit().putInt(prefKey, currentThreshold).apply();
    }

    private static void sendNotification(Context context, String title, String message) {
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Alerts when monthly spending reaches 80% or exceeds 100%.");
            manager.createNotificationChannel(channel);
        }

        Intent intent = new Intent(context, BudgetActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_budget)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        manager.notify(NOTIFICATION_ID, builder.build());
    }
}
